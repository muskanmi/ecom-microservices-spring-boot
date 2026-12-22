import api from "./api";

export const getNotifications = (params = {}) =>
  api.get("/api/seller/notifications", { params });

// Light call used for the bell badge, so polling stays cheap.
export const getUnreadCount = () =>
  api.get("/api/seller/notifications/unread-count");

export const markNotificationsRead = (keys) =>
  api.post("/api/seller/notifications/read", { keys });

export const markAllNotificationsRead = () =>
  api.post("/api/seller/notifications/read-all");

// Lets the bell and the full page stay in sync without a shared store.
export const NOTIFICATIONS_CHANGED = "seller-notifications-changed";
export const announceNotificationsChanged = () =>
  window.dispatchEvent(new Event(NOTIFICATIONS_CHANGED));
