const API_URL = import.meta.env.VITE_API_URL;

async function postAuth(path, body) {
  let response;
  try {
    response = await fetch(`${API_URL}/api/auth${path}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
  } catch {
    throw new Error("Unable to connect. Check whether Auth Service is running.");
  }

  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    const message = data.message || "Login failed. Check your credentials.";
    // same shape the shared TwoFactorStep reads from axios errors
    throw Object.assign(new Error(message), {
      response: { status: response.status, data: { message } },
    });
  }

  return { data };
}

// Two-factor authentication (identified by the challenge token returned from login)
export const mfaApi = {
  mfaSetupStart: (challengeToken) => postAuth("/2fa/setup/start", { challengeToken }),
  mfaEmailSend: (challengeToken) => postAuth("/2fa/email/send", { challengeToken }),
  mfaSetupConfirm: (challengeToken, method, code) =>
    postAuth("/2fa/setup/confirm", { challengeToken, method, code }),
  mfaVerify: (challengeToken, method, code) =>
    postAuth("/2fa/verify", { challengeToken, method, code }),
};

/** Step 1. Returns either a login result or a 2FA challenge (mfaRequired / mfaSetupRequired). */
export async function loginAdmin(credentials) {
  const { data } = await postAuth("/login", credentials);

  if (data.mfaRequired || data.mfaSetupRequired) {
    return data;
  }

  return finishAdminLogin(data);
}

/** Confirms the account is an admin and can reach the admin API. */
export async function finishAdminLogin(data) {
  if (data.role !== "ADMIN" || !data.token) {
    throw new Error("Access denied. An Admin account is required.");
  }

  const dashboardResponse = await fetch(`${API_URL}/api/admin/dashboard`, {
    headers: {
      Authorization: `Bearer ${data.token}`,
    },
  });

  if (!dashboardResponse.ok) {
    throw new Error("Admin verification failed. Please try again.");
  }

  return data;
}

export function logoutAdmin() {
  sessionStorage.removeItem("adminToken");
  sessionStorage.removeItem("adminUserId");
  sessionStorage.removeItem("adminRole");
}
