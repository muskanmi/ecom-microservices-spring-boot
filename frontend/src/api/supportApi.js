import axios from "axios";

const supportApi = axios.create({
  baseURL: `${import.meta.env.VITE_API_URL}/api/support`,
  headers: { "Content-Type": "application/json" },
  timeout: 60000,
});

export const sendSupportMessage = (message, token) =>
  supportApi.post(
    "/chat",
    { message },
    { headers: { Authorization: `Bearer ${token}` } },
  );

export const answerSupportAction = (actionId, decision, token) =>
  supportApi.post(
    `/actions/${actionId}/${decision}`,
    {},
    { headers: { Authorization: `Bearer ${token}` } },
  );

export const loadSupportHistory = (token) =>
  supportApi.get("/history", { headers: { Authorization: `Bearer ${token}` } });

export const clearSupportHistory = (token) =>
  supportApi.delete("/history", { headers: { Authorization: `Bearer ${token}` } });

// ---- AI shopping features ----
export const aiSearch = (query, token) =>
  supportApi.post("/ai/search", { query }, { headers: { Authorization: `Bearer ${token}` } });

export const aiPhotoSearch = (file, token) => {
  const form = new FormData();
  form.append("image", file);
  return supportApi.post("/ai/photo-search", form, {
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "multipart/form-data" },
  });
};

export const aiReviewSummary = (productId, token) =>
  supportApi.get(`/ai/review-summary/${productId}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
