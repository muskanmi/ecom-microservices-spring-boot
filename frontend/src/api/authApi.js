import axios from "axios";

const API_URL = `${import.meta.env.VITE_API_URL}/api/auth`;

const authApi = axios.create({
  baseURL: API_URL,
  headers: {
    "Content-Type": "application/json",
  },
});

export const registerUser = (data) => {
  return authApi.post("/register", data);
};

export const loginUser = (data) => {
  return authApi.post("/login", data);
};

// ---- Two-factor authentication (public endpoints, identified by the challenge token) ----
export const mfaSetupStart = (challengeToken) =>
  authApi.post("/2fa/setup/start", { challengeToken });

export const mfaEmailSend = (challengeToken) =>
  authApi.post("/2fa/email/send", { challengeToken });

export const mfaSetupConfirm = (challengeToken, method, code) =>
  authApi.post("/2fa/setup/confirm", { challengeToken, method, code });

export const mfaVerify = (challengeToken, method, code) =>
  authApi.post("/2fa/verify", { challengeToken, method, code });

export const currentUser = (token) => {
  return authApi.get("/me", {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });
};

export const updateProfile = (data, token) => {
  return authApi.put("/me", data, {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });
};

export const uploadAvatar = (file, token) => {
  const formData = new FormData();
  formData.append("file", file);

  return authApi.post("/me/avatar", formData, {
    headers: {
      Authorization: `Bearer ${token}`,
      "Content-Type": "multipart/form-data",
    },
  });
};

export const changePassword = (data, token) => {
  return authApi.put("/me/password", data, {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });
};

export default authApi;
