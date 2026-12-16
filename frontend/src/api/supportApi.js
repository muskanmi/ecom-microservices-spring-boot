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
