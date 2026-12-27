// Browser-side payment preferences. Only non-sensitive reference data is kept:
// card network, last 4 digits, expiry, name, UPI ID. Never a full card number or CVV.
export const userKeyOf = (user) =>
  user?.id ?? user?.userId ?? user?.email ?? user?.name ?? "guest";

const methodsKey = (user) => `marketplace_payment_methods_${userKeyOf(user)}`;
const preferredKey = (user) => `marketplace_preferred_payment_${userKeyOf(user)}`;

export function loadMethods(user) {
  try {
    const parsed = JSON.parse(localStorage.getItem(methodsKey(user)) || "[]");
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function saveMethods(user, methods) {
  try {
    localStorage.setItem(methodsKey(user), JSON.stringify(methods));
  } catch {
    /* storage unavailable */
  }
}

export function loadPreferredProvider(user) {
  try {
    const value = localStorage.getItem(preferredKey(user));
    return value === "STRIPE" || value === "RAZORPAY" ? value : "";
  } catch {
    return "";
  }
}

export function savePreferredProvider(user, provider) {
  try {
    localStorage.setItem(preferredKey(user), provider);
  } catch {
    /* storage unavailable */
  }
}
