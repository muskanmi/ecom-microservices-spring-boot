import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Box,
  Button,
  Chip,
  Container,
  Paper,
  Skeleton,
  Stack,
  Typography,
} from "@mui/material";
import {
  CreditCardOutlined,
  DoneAllRounded,
  ChevronRightRounded,
  Inventory2Outlined,
  LocalShippingOutlined,
  NotificationsNoneOutlined,
  AssignmentReturnOutlined,
} from "@mui/icons-material";
import { useNavigate } from "react-router-dom";

import { useAuth } from "../context/AuthContext";
import { getCustomerNotifications } from "../api/orderApi";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  paper: "#FFFCF5",
  border: "#E5DDD0",
  muted: "#756F64",
};

const TYPES = {
  ORDER: { label: "Orders", Icon: Inventory2Outlined, bg: "#E6F1EE", color: "#1F4D47" },
  SHIPPING: { label: "Shipping", Icon: LocalShippingOutlined, bg: "#EDF4FF", color: "#3569C8" },
  PAYMENT: { label: "Payments", Icon: CreditCardOutlined, bg: "#FFF4D8", color: "#B7791F" },
  RETURN: { label: "Returns", Icon: AssignmentReturnOutlined, bg: "#F2ECFF", color: "#6C47B8" },
};

const FILTERS = [
  { key: "ALL", label: "All" },
  { key: "UNREAD", label: "Unread" },
  ...Object.entries(TYPES).map(([key, value]) => ({ key, label: value.label })),
];

const POLL_MS = 60000;

const timeAgo = (iso) => {
  if (!iso) return "";
  const minutes = Math.floor(Math.max(0, Date.now() - new Date(iso).getTime()) / 60000);
  if (minutes < 1) return "Just now";
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} hr ago`;
  const days = Math.floor(hours / 24);
  if (days < 7) return `${days} day${days > 1 ? "s" : ""} ago`;
  return new Date(iso).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
};

const dayGroup = (iso) => {
  const date = new Date(iso);
  const startOf = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate());
  const days = Math.round((startOf(new Date()) - startOf(date)) / 86400000);
  if (days <= 0) return "Today";
  if (days === 1) return "Yesterday";
  if (days < 7) return "This week";
  return date.toLocaleDateString("en-IN", { month: "long", year: "numeric" });
};

// Read state is kept in this browser. Anything older than the first visit
// counts as read, so a customer is not shown their whole history as unread.
const readState = (storageKey) => {
  try {
    const raw = JSON.parse(localStorage.getItem(storageKey) || "null");
    if (raw && raw.baseline) {
      return { baseline: raw.baseline, read: new Set(raw.read || []) };
    }
  } catch {
    /* fall through to a fresh state */
  }
  return { baseline: new Date().toISOString(), read: new Set() };
};

const persist = (storageKey, state) => {
  try {
    localStorage.setItem(
      storageKey,
      JSON.stringify({ baseline: state.baseline, read: [...state.read].slice(-500) }),
    );
  } catch {
    /* storage unavailable: read state just resets on reload */
  }
};

export default function NotificationsPage() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const storageKey = `marketplace_notifications_${user?.id ?? "guest"}`;

  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [state, setState] = useState(() => readState(storageKey));

  useEffect(() => {
    // Make sure the baseline is saved on the very first visit.
    persist(storageKey, state);
  }, [storageKey, state]);

  const load = useCallback(async () => {
    if (!user?.id) return;
    try {
      const token = localStorage.getItem("token");
      const response = await getCustomerNotifications(token, user.id);
      setItems(response.data || []);
      setError("");
    } catch {
      setError("We could not load your notifications. Please try again.");
    } finally {
      setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    const first = setTimeout(load, 0);
    const timer = setInterval(load, POLL_MS);
    return () => {
      clearTimeout(first);
      clearInterval(timer);
    };
  }, [load]);

  const isUnread = useCallback(
    (item) =>
      !state.read.has(item.key) &&
      new Date(item.createdAt) > new Date(state.baseline),
    [state],
  );

  const unread = items.filter(isUnread).length;

  const visible = useMemo(() => {
    if (filter === "ALL") return items;
    if (filter === "UNREAD") return items.filter(isUnread);
    return items.filter((item) => item.type === filter);
  }, [items, filter, isUnread]);

  const groups = useMemo(() => {
    const map = new Map();
    visible.forEach((item) => {
      const label = dayGroup(item.createdAt);
      if (!map.has(label)) map.set(label, []);
      map.get(label).push(item);
    });
    return [...map.entries()];
  }, [visible]);

  const markRead = (keys) =>
    setState((current) => ({
      ...current,
      read: new Set([...current.read, ...keys]),
    }));

  const open = (item) => {
    markRead([item.key]);
    navigate(item.link);
  };

  return (
    <Container maxWidth="md" sx={{ py: { xs: 3, md: 5 } }}>
      <Stack
        direction={{ xs: "column", sm: "row" }}
        justifyContent="space-between"
        alignItems={{ xs: "flex-start", sm: "flex-end" }}
        spacing={2}
        sx={{ mb: 3 }}
      >
        <Box>
          <Typography sx={{ fontSize: 12, letterSpacing: "0.18em", color: COLORS.muted, fontWeight: 700 }}>
            MARKETPLACE · YOUR ACCOUNT
          </Typography>
          <Typography component="h1" sx={{ fontSize: { xs: 30, md: 40 }, fontWeight: 800, color: COLORS.ink }}>
            Notifications
          </Typography>
          <Typography sx={{ color: COLORS.muted, mt: 0.5 }}>
            Updates on your orders, deliveries, payments and returns.
          </Typography>
        </Box>

        <Button
          variant="contained"
          startIcon={<DoneAllRounded />}
          disabled={unread === 0}
          onClick={() => markRead(items.map((item) => item.key))}
          sx={{
            textTransform: "none",
            fontWeight: 700,
            borderRadius: 2,
            px: 2.5,
            backgroundColor: COLORS.ink,
            color: "#FFFFFF",
            boxShadow: "none",
            "&:hover": { backgroundColor: "#103331", boxShadow: "none" },
            "&.Mui-disabled": { backgroundColor: "#CFC8BA", color: "#FFFFFF" },
          }}
        >
          Mark all as read
        </Button>
      </Stack>

      <Stack direction="row" spacing={1} sx={{ mb: 3, flexWrap: "wrap", rowGap: 1 }}>
        {FILTERS.map((f) => {
          const active = filter === f.key;
          return (
            <Chip
              key={f.key}
              clickable
              onClick={() => setFilter(f.key)}
              label={f.key === "UNREAD" && unread > 0 ? `${f.label} (${unread})` : f.label}
              sx={{
                fontWeight: 700,
                px: 0.5,
                color: active ? "#FFFFFF" : COLORS.ink,
                backgroundColor: active ? COLORS.ink : "#FFFFFF",
                border: `1px solid ${active ? COLORS.ink : COLORS.border}`,
                "&:hover": { backgroundColor: active ? COLORS.ink : "#F4EEDF" },
              }}
            />
          );
        })}
      </Stack>

      {error && (
        <Paper elevation={0} sx={{ p: 2, mb: 2, borderRadius: 2, backgroundColor: "#FFF0F0", color: "#C83D3D" }}>
          {error}{" "}
          <Button size="small" onClick={load} sx={{ textTransform: "none", fontWeight: 700 }}>
            Retry
          </Button>
        </Paper>
      )}

      {loading && (
        <Stack spacing={1.5}>
          {[0, 1, 2, 3].map((i) => (
            <Skeleton key={i} variant="rounded" height={86} sx={{ borderRadius: 3 }} />
          ))}
        </Stack>
      )}

      {!loading && !error && visible.length === 0 && (
        <Paper
          elevation={0}
          sx={{
            p: { xs: 4, md: 8 },
            textAlign: "center",
            borderRadius: 4,
            border: `1px dashed ${COLORS.border}`,
            backgroundColor: COLORS.paper,
          }}
        >
          <Box
            sx={{
              width: 72,
              height: 72,
              mx: "auto",
              mb: 2,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              borderRadius: "50%",
              backgroundColor: "#E6F1EE",
              color: COLORS.ink,
            }}
          >
            <NotificationsNoneOutlined sx={{ fontSize: 36 }} />
          </Box>
          <Typography sx={{ fontSize: 20, fontWeight: 800, color: COLORS.ink }}>
            {filter === "UNREAD" ? "You are all caught up" : "No notifications yet"}
          </Typography>
          <Typography sx={{ color: COLORS.muted, mt: 0.5, mb: 3 }}>
            Order confirmations, shipping updates and refunds will appear here.
          </Typography>
          <Button
            variant="contained"
            onClick={() => navigate("/products")}
            sx={{
              textTransform: "none",
              fontWeight: 700,
              borderRadius: 2,
              backgroundColor: COLORS.gold,
              color: "#2C271F",
              boxShadow: "none",
              "&:hover": { backgroundColor: "#D59418", boxShadow: "none" },
            }}
          >
            Start shopping
          </Button>
        </Paper>
      )}

      {!loading &&
        groups.map(([label, group]) => (
          <Box key={label} sx={{ mb: 3 }}>
            <Typography
              sx={{
                mb: 1.25,
                fontSize: 12,
                fontWeight: 800,
                letterSpacing: "0.16em",
                textTransform: "uppercase",
                color: COLORS.muted,
              }}
            >
              {label}
            </Typography>

            <Stack spacing={1.5}>
              {group.map((item) => {
                const meta = TYPES[item.type] || TYPES.ORDER;
                const Icon = meta.Icon;
                const fresh = isUnread(item);

                return (
                  <Paper
                    key={item.key}
                    elevation={0}
                    onClick={() => open(item)}
                    sx={{
                      position: "relative",
                      overflow: "hidden",
                      display: "flex",
                      alignItems: "center",
                      gap: 2,
                      p: 2,
                      cursor: "pointer",
                      borderRadius: 3,
                      border: `1px solid ${fresh ? "#F0D9A0" : COLORS.border}`,
                      backgroundColor: fresh ? "#FFF9EA" : "#FFFFFF",
                      transition: "transform .15s, box-shadow .15s",
                      "&:hover": {
                        transform: "translateY(-2px)",
                        boxShadow: "0 8px 22px rgba(23,63,61,0.12)",
                      },
                      "&::before": fresh
                        ? {
                            content: '""',
                            position: "absolute",
                            left: 0,
                            top: 0,
                            bottom: 0,
                            width: 4,
                            backgroundColor: COLORS.gold,
                          }
                        : {},
                    }}
                  >
                    <Box
                      sx={{
                        width: 48,
                        height: 48,
                        flexShrink: 0,
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        borderRadius: 2.5,
                        backgroundColor: meta.bg,
                        color: meta.color,
                      }}
                    >
                      <Icon />
                    </Box>

                    <Box sx={{ minWidth: 0, flex: 1 }}>
                      <Stack direction="row" spacing={1} alignItems="center" sx={{ flexWrap: "wrap" }}>
                        <Typography sx={{ fontWeight: fresh ? 800 : 600, color: "#27231E" }}>
                          {item.title}
                        </Typography>
                        {fresh && (
                          <Chip
                            size="small"
                            label="NEW"
                            sx={{ height: 20, fontWeight: 800, fontSize: 11, backgroundColor: COLORS.gold, color: COLORS.ink }}
                          />
                        )}
                      </Stack>
                      <Typography
                        sx={{
                          mt: 0.25,
                          fontSize: 14,
                          color: COLORS.muted,
                          display: "-webkit-box",
                          WebkitLineClamp: 2,
                          WebkitBoxOrient: "vertical",
                          overflow: "hidden",
                        }}
                      >
                        {item.message}
                      </Typography>
                    </Box>

                    <Typography sx={{ display: { xs: "none", sm: "block" }, fontSize: 12.5, color: COLORS.muted, whiteSpace: "nowrap" }}>
                      {timeAgo(item.createdAt)}
                    </Typography>
                    <ChevronRightRounded sx={{ color: "#B0A58F" }} />
                  </Paper>
                );
              })}
            </Stack>
          </Box>
        ))}
    </Container>
  );
}
