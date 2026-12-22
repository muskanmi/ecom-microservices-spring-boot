import axios from "axios";

const API_URL = `${import.meta.env.VITE_API_URL}/api/orders`;

export const createOrder = (orderData, token, userId) =>
  axios.post(API_URL, orderData, {
    headers: {
      Authorization: `Bearer ${token}`,
      "X-User-Id": userId,
      "Content-Type": "application/json",
    },
  });

export const getOrders = (token, userId) =>
  axios.get(API_URL, {
    headers: {
      Authorization: `Bearer ${token}`,
      "X-User-Id": userId,
    },
  });

export const getOrderById = (orderId, token, userId) =>
  axios.get(`${API_URL}/${orderId}`, {
    headers: {
      Authorization: `Bearer ${token}`,
      "X-User-Id": userId,
    },
  });

export const cancelOrder = (orderId, token, userId) =>
  axios.post(
    `${API_URL}/${orderId}/cancel`,
    {},
    {
      headers: {
        Authorization: `Bearer ${token}`,
        "X-User-Id": userId,
        "Content-Type": "application/json",
      },
    },
  );

// ---- Tracking timeline and returns ----
const authHeaders = (token, userId) => ({
  Authorization: `Bearer ${token}`,
  "X-User-Id": userId,
});

export const getOrderTimeline = (orderId, token, userId) =>
  axios.get(`${API_URL}/${orderId}/timeline`, { headers: authHeaders(token, userId) });

export const getOrderReturns = (orderId, token, userId) =>
  axios.get(`${API_URL}/${orderId}/returns`, { headers: authHeaders(token, userId) });

export const requestReturn = (orderId, data, token, userId) =>
  axios.post(`${API_URL}/${orderId}/returns`, data, { headers: authHeaders(token, userId) });

export const downloadInvoice = async (orderId, orderNumber, token, userId) => {
  const response = await axios.get(`${API_URL}/${orderId}/invoice`, {
    headers: authHeaders(token, userId),
    responseType: "blob",
  });
  const url = window.URL.createObjectURL(response.data);
  const link = document.createElement("a");
  link.href = url;
  link.download = `invoice-${orderNumber || orderId}.pdf`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(url);
};

// ---- Customer notifications (order, shipping, payment and return updates) ----
export const getCustomerNotifications = (token, userId, limit = 100) =>
  axios.get(`${API_URL}/notifications`, {
    params: { limit },
    headers: authHeaders(token, userId),
  });
