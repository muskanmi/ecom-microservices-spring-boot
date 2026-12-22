import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  Badge,
  Box,
  Button,
  Divider,
  IconButton,
  Popover,
  Tooltip,
  Typography,
} from "@mui/material";
import NotificationsNoneOutlinedIcon from "@mui/icons-material/NotificationsNoneOutlined";
import ShoppingBagOutlinedIcon from "@mui/icons-material/ShoppingBagOutlined";
import AssignmentReturnOutlinedIcon from "@mui/icons-material/AssignmentReturnOutlined";
import Inventory2OutlinedIcon from "@mui/icons-material/Inventory2Outlined";
import { useNavigate } from "react-router-dom";

import { getOrders, getReturns } from "../services/orderApi";
import { getProducts } from "../services/productApi";

const COLORS = { teal: "#1F4D47", gold: "#D6A63A", ink: "#2B2B2B", mute: "#7A7467" };
const POLL_MS = 30000;
const LOW_STOCK = 5;
const MAX_SHOWN = 20;
const STORAGE_KEY = "seller-notifications-read";

const money = (value) =>
  `₹${Number(value ?? 0).toLocaleString("en-IN", { maximumFractionDigits: 2 })}`;

const timeAgo = (iso) => {
  if (!iso) return "";
  const diff = Math.max(0, Date.now() - new Date(iso).getTime());
  const minutes = Math.floor(diff / 60000);
  if (minutes < 1) return "just now";
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} hr ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days} day${days > 1 ? "s" : ""} ago`;
  return new Date(iso).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
};

// Read-state lives in the browser. `null` means "never opened before", in
// which case everything that exists right now is treated as already read so
// that only genuinely new activity shows up as unread.
const loadRead = () => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? new Set(JSON.parse(raw)) : null;
  } catch {
    return null;
  }
};

const saveRead = (set) => {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify([...set].slice(-500)));
  } catch {
    /* storage unavailable: unread state just resets on reload */
  }
};

const buildNotifications = (orders, returns, products) => {
  const items = [];

  orders.forEach((order) => {
    const status = String(order.status ?? "").toUpperCase();
    if (status === "CANCELLED") return;
    const lines = order.items ?? [];
    const names = lines.map((line) => line.productName).filter(Boolean);
    const first = names[0] ?? "your product";
    const more = names.length > 1 ? ` +${names.length - 1} more` : "";
    const paid = String(order.paymentStatus ?? "").toUpperCase() === "PAID";

    items.push({
      id: `order-${order.id}`,
      type: "order",
      title: paid ? "New order received" : "New order placed",
      body: `${order.orderNumber ?? `#${order.id}`} · ${first}${more} · ${money(
        order.totalAmount
      )}`,
      time: order.createdAt,
      link: `/admin/orders/${order.id}`,
    });
  });

  returns.forEach((ret) => {
    const status = String(ret.status ?? "").toUpperCase();
    if (!status.includes("REQUEST") && !status.includes("PENDING")) return;
    items.push({
      id: `return-${ret.id}`,
      type: "return",
      title: "Return requested",
      body: `Order #${ret.orderId} · ${ret.reason ?? "No reason given"}`,
      time: ret.createdAt,
      link: "/admin/returns",
    });
  });

  products.forEach((product) => {
    const stock = Number(product?.stock ?? product?.stockQuantity ?? 0);
    if (stock > LOW_STOCK) return;
    items.push({
      id: `stock-${product.id}-${stock}`,
      type: "stock",
      title: stock <= 0 ? "Out of stock" : "Low stock",
      body: `${product.name} · ${stock <= 0 ? "0 left" : `${stock} left`}`,
      time: null,
      link: `/admin/products/${product.id}`,
    });
  });

  return items
    .sort((a, b) => {
      if (!a.time && !b.time) return 0;
      if (!a.time) return 1;
      if (!b.time) return -1;
      return new Date(b.time) - new Date(a.time);
    })
    .slice(0, MAX_SHOWN);
};

const ICONS = {
  order: ShoppingBagOutlinedIcon,
  return: AssignmentReturnOutlinedIcon,
  stock: Inventory2OutlinedIcon,
};

function NotificationBell() {
  const navigate = useNavigate();
  const [anchorEl, setAnchorEl] = useState(null);
  const [notifications, setNotifications] = useState([]);
  const [readIds, setReadIds] = useState(() => loadRead() ?? new Set());
  const [loaded, setLoaded] = useState(false);
  const firstRunRef = useRef(loadRead() === null);

  const refresh = useCallback(async () => {
    try {
      // Each call is independent so one failing service does not hide the rest.
      const [orders, returns, products] = await Promise.all([
        getOrders().then((r) => r.data ?? []).catch(() => []),
        getReturns().then((r) => r.data ?? []).catch(() => []),
        getProducts().then((r) => r.data ?? []).catch(() => []),
      ]);
      const next = buildNotifications(orders, returns, products);
      setNotifications(next);

      if (firstRunRef.current) {
        firstRunRef.current = false;
        const baseline = new Set(next.map((n) => n.id));
        saveRead(baseline);
        setReadIds(baseline);
      }
      setLoaded(true);
    } catch (error) {
      console.error("Failed to load notifications:", error);
    }
  }, []);

  useEffect(() => {
    if (!localStorage.getItem("token")) return undefined;
    const first = setTimeout(refresh, 0);
    const timer = setInterval(refresh, POLL_MS);
    return () => {
      clearTimeout(first);
      clearInterval(timer);
    };
  }, [refresh]);

  const unreadCount = useMemo(
    () => notifications.filter((n) => !readIds.has(n.id)).length,
    [notifications, readIds]
  );

  const markRead = (ids) => {
    const next = new Set(readIds);
    ids.forEach((id) => next.add(id));
    saveRead(next);
    setReadIds(next);
  };

  const open = (event) => {
    setAnchorEl(event.currentTarget);
    refresh();
  };

  const handleClick = (notification) => {
    markRead([notification.id]);
    setAnchorEl(null);
    navigate(notification.link);
  };

  return (
    <>
      <Tooltip title="Notifications">
        <IconButton
          aria-label="Notifications"
          size="small"
          onClick={open}
          sx={{ color: COLORS.teal }}
        >
          <Badge
            badgeContent={unreadCount}
            max={9}
            invisible={unreadCount === 0}
            sx={{
              "& .MuiBadge-badge": {
                backgroundColor: COLORS.gold,
                color: "#fff",
                fontSize: 10,
                minWidth: 16,
                height: 16,
              },
            }}
          >
            <NotificationsNoneOutlinedIcon />
          </Badge>
        </IconButton>
      </Tooltip>

      <Popover
        open={Boolean(anchorEl)}
        anchorEl={anchorEl}
        onClose={() => setAnchorEl(null)}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
        transformOrigin={{ vertical: "top", horizontal: "right" }}
        slotProps={{
          paper: {
            sx: { width: 380, maxHeight: 480, mt: 1, borderRadius: 0 },
          },
        }}
      >
        <Box
          sx={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            px: 2,
            py: 1.5,
          }}
        >
          <Typography sx={{ fontWeight: 700, color: COLORS.ink }}>
            Notifications
          </Typography>
          <Button
            size="small"
            disabled={unreadCount === 0}
            onClick={() => markRead(notifications.map((n) => n.id))}
            sx={{ color: COLORS.teal, textTransform: "none" }}
          >
            Mark all read
          </Button>
        </Box>
        <Divider />

        {!loaded && (
          <Typography sx={{ p: 3, color: COLORS.mute, fontSize: 14 }}>
            Loading...
          </Typography>
        )}

        {loaded && notifications.length === 0 && (
          <Typography sx={{ p: 3, color: COLORS.mute, fontSize: 14 }}>
            You are all caught up. New orders for your products will appear
            here.
          </Typography>
        )}

        {notifications.map((notification) => {
          const Icon = ICONS[notification.type];
          const unread = !readIds.has(notification.id);
          return (
            <Box
              key={notification.id}
              onClick={() => handleClick(notification)}
              sx={{
                display: "flex",
                gap: 1.5,
                px: 2,
                py: 1.5,
                cursor: "pointer",
                backgroundColor: unread ? "#FBF4E2" : "transparent",
                borderBottom: "1px solid #EEE8DA",
                "&:hover": { backgroundColor: "#F4EEDF" },
              }}
            >
              <Icon sx={{ color: COLORS.teal, mt: 0.25 }} fontSize="small" />
              <Box sx={{ minWidth: 0, flex: 1 }}>
                <Typography
                  sx={{
                    fontSize: 14,
                    fontWeight: unread ? 700 : 500,
                    color: COLORS.ink,
                  }}
                >
                  {notification.title}
                </Typography>
                <Typography
                  noWrap
                  sx={{ fontSize: 13, color: COLORS.mute }}
                  title={notification.body}
                >
                  {notification.body}
                </Typography>
                {notification.time && (
                  <Typography sx={{ fontSize: 12, color: COLORS.mute }}>
                    {timeAgo(notification.time)}
                  </Typography>
                )}
              </Box>
              {unread && (
                <Box
                  sx={{
                    width: 8,
                    height: 8,
                    borderRadius: "50%",
                    backgroundColor: COLORS.gold,
                    mt: 0.75,
                  }}
                />
              )}
            </Box>
          );
        })}
      </Popover>
    </>
  );
}

export default NotificationBell;
