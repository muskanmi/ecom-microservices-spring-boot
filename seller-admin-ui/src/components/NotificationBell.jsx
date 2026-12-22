import { useCallback, useEffect, useRef, useState } from "react";
import {
  Badge,
  Box,
  Button,
  Divider,
  IconButton,
  Popover,
  Skeleton,
  Tooltip,
  Typography,
} from "@mui/material";
import NotificationsNoneOutlinedIcon from "@mui/icons-material/NotificationsNoneOutlined";
import NotificationsActiveOutlinedIcon from "@mui/icons-material/NotificationsActiveOutlined";
import DoneAllRoundedIcon from "@mui/icons-material/DoneAllRounded";
import ArrowForwardRoundedIcon from "@mui/icons-material/ArrowForwardRounded";
import { useNavigate } from "react-router-dom";

import {
  NOTIFICATIONS_CHANGED,
  announceNotificationsChanged,
  getNotifications,
  getUnreadCount,
  markAllNotificationsRead,
  markNotificationsRead,
} from "../services/notificationApi";
import { TYPE_META, timeAgo } from "./notificationMeta";

const C = { teal: "#173F3D", gold: "#E4A93B", ink: "#27231E", mute: "#756F64" };
const POLL_MS = 30000;
const TABS = [
  { key: "", label: "All" },
  { key: "ORDER", label: "Orders" },
  { key: "RETURN", label: "Returns" },
  { key: "STOCK", label: "Stock" },
];

function NotificationBell() {
  const navigate = useNavigate();
  const [anchorEl, setAnchorEl] = useState(null);
  const [unreadCount, setUnreadCount] = useState(0);
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(false);
  const [tab, setTab] = useState("");
  const [ringing, setRinging] = useState(false);
  const previousCount = useRef(0);

  const refreshCount = useCallback(async () => {
    try {
      const { data } = await getUnreadCount();
      const next = Number(data?.unreadCount ?? 0);
      // Ring the bell when something new arrives while the page is open.
      if (next > previousCount.current) {
        setRinging(true);
        setTimeout(() => setRinging(false), 1200);
      }
      previousCount.current = next;
      setUnreadCount(next);
    } catch {
      /* the badge simply keeps its last value */
    }
  }, []);

  const loadList = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await getNotifications({ limit: 30 });
      setItems(data?.items ?? []);
      setUnreadCount(Number(data?.unreadCount ?? 0));
      previousCount.current = Number(data?.unreadCount ?? 0);
    } catch {
      setItems([]);
    } finally {
      setLoading(false);
    }
  }, []);

  // One tiny request every 30 s keeps the badge fresh.
  useEffect(() => {
    if (!localStorage.getItem("token")) return undefined;
    const first = setTimeout(refreshCount, 0);
    const timer = setInterval(refreshCount, POLL_MS);
    const onChange = () => refreshCount();
    window.addEventListener(NOTIFICATIONS_CHANGED, onChange);
    return () => {
      clearTimeout(first);
      clearInterval(timer);
      window.removeEventListener(NOTIFICATIONS_CHANGED, onChange);
    };
  }, [refreshCount]);

  const open = (event) => {
    setAnchorEl(event.currentTarget);
    loadList();
  };
  const close = () => setAnchorEl(null);

  const handleItemClick = async (item) => {
    close();
    if (!item.read) {
      setItems((current) =>
        current.map((n) => (n.key === item.key ? { ...n, read: true } : n))
      );
      setUnreadCount((count) => Math.max(0, count - 1));
      try {
        await markNotificationsRead([item.key]);
        announceNotificationsChanged();
      } catch {
        /* it will show as unread again on the next refresh */
      }
    }
    navigate(item.link);
  };

  const handleMarkAll = async () => {
    setItems((current) => current.map((n) => ({ ...n, read: true })));
    setUnreadCount(0);
    previousCount.current = 0;
    try {
      await markAllNotificationsRead();
      announceNotificationsChanged();
    } catch {
      loadList();
    }
  };

  const visible = tab ? items.filter((n) => n.type === tab) : items;

  return (
    <>
      <Tooltip title="Notifications">
        <IconButton
          aria-label="Notifications"
          onClick={open}
          sx={{
            color: C.teal,
            backgroundColor: anchorEl ? "#F1EAD9" : "transparent",
            "&:hover": { backgroundColor: "#F1EAD9" },
            "@keyframes ring": {
              "0%,100%": { transform: "rotate(0)" },
              "15%": { transform: "rotate(14deg)" },
              "30%": { transform: "rotate(-12deg)" },
              "45%": { transform: "rotate(9deg)" },
              "60%": { transform: "rotate(-6deg)" },
              "75%": { transform: "rotate(3deg)" },
            },
            "& svg": {
              animation: ringing ? "ring 1s ease-in-out" : "none",
              transformOrigin: "top center",
            },
          }}
        >
          <Badge
            badgeContent={unreadCount}
            max={99}
            invisible={unreadCount === 0}
            sx={{
              "& .MuiBadge-badge": {
                backgroundColor: C.gold,
                color: C.teal,
                fontWeight: 800,
                fontSize: 11,
                minWidth: 18,
                height: 18,
                border: "2px solid #FFFCF6",
              },
            }}
          >
            {unreadCount > 0 ? (
              <NotificationsActiveOutlinedIcon />
            ) : (
              <NotificationsNoneOutlinedIcon />
            )}
          </Badge>
        </IconButton>
      </Tooltip>

      <Popover
        open={Boolean(anchorEl)}
        anchorEl={anchorEl}
        onClose={close}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
        transformOrigin={{ vertical: "top", horizontal: "right" }}
        slotProps={{
          paper: {
            sx: {
              width: 420,
              maxWidth: "calc(100vw - 24px)",
              mt: 1.5,
              borderRadius: "16px",
              overflow: "hidden",
              border: "1px solid #E7DDCC",
              boxShadow: "0 24px 60px rgba(23,63,61,0.22)",
            },
          },
        }}
      >
        {/* Header */}
        <Box
          sx={{
            px: 2.5,
            pt: 2.25,
            pb: 1.5,
            background: "linear-gradient(135deg, #173F3D 0%, #25605B 100%)",
            color: "#fff",
          }}
        >
          <Box sx={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
            <Box sx={{ display: "flex", alignItems: "center", gap: 1.25 }}>
              <Typography sx={{ fontSize: 18, fontWeight: 800 }}>
                Notifications
              </Typography>
              {unreadCount > 0 && (
                <Box
                  sx={{
                    px: 1,
                    py: 0.15,
                    borderRadius: 99,
                    fontSize: 12,
                    fontWeight: 800,
                    backgroundColor: C.gold,
                    color: C.teal,
                  }}
                >
                  {unreadCount} new
                </Box>
              )}
            </Box>
            <Button
              size="small"
              disabled={unreadCount === 0}
              onClick={handleMarkAll}
              startIcon={<DoneAllRoundedIcon fontSize="small" />}
              sx={{
                color: "#fff",
                textTransform: "none",
                fontWeight: 700,
                "&.Mui-disabled": { color: "rgba(255,255,255,0.45)" },
              }}
            >
              Mark all read
            </Button>
          </Box>

          <Box sx={{ display: "flex", gap: 0.75, mt: 1.75 }}>
            {TABS.map((t) => (
              <Box
                key={t.key || "all"}
                component="button"
                type="button"
                onClick={() => setTab(t.key)}
                sx={{
                  cursor: "pointer",
                  border: "none",
                  px: 1.5,
                  py: 0.6,
                  borderRadius: 99,
                  fontSize: 13,
                  fontWeight: 700,
                  fontFamily: "inherit",
                  color: tab === t.key ? C.teal : "rgba(255,255,255,0.85)",
                  backgroundColor:
                    tab === t.key ? "#fff" : "rgba(255,255,255,0.12)",
                  "&:hover": {
                    backgroundColor:
                      tab === t.key ? "#fff" : "rgba(255,255,255,0.22)",
                  },
                }}
              >
                {t.label}
              </Box>
            ))}
          </Box>
        </Box>

        {/* Body */}
        <Box sx={{ maxHeight: 420, overflowY: "auto", backgroundColor: "#FFFCF6" }}>
          {loading &&
            [0, 1, 2, 3].map((i) => (
              <Box key={i} sx={{ display: "flex", gap: 1.5, px: 2.5, py: 1.75 }}>
                <Skeleton variant="circular" width={42} height={42} />
                <Box sx={{ flex: 1 }}>
                  <Skeleton width="45%" />
                  <Skeleton width="85%" />
                </Box>
              </Box>
            ))}

          {!loading && visible.length === 0 && (
            <Box sx={{ py: 6, px: 3, textAlign: "center" }}>
              <Box
                sx={{
                  width: 64,
                  height: 64,
                  mx: "auto",
                  mb: 1.5,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  borderRadius: "50%",
                  backgroundColor: "#E6F1EE",
                  color: C.teal,
                }}
              >
                <NotificationsNoneOutlinedIcon sx={{ fontSize: 32 }} />
              </Box>
              <Typography sx={{ fontWeight: 800, color: C.ink }}>
                You&apos;re all caught up
              </Typography>
              <Typography sx={{ fontSize: 13.5, color: C.mute, mt: 0.5 }}>
                New orders, return requests and low-stock alerts will show up
                here.
              </Typography>
            </Box>
          )}

          {!loading &&
            visible.map((item) => {
              const meta = TYPE_META[item.type] || TYPE_META.ORDER;
              const Icon = meta.Icon;
              return (
                <Box
                  key={item.key}
                  onClick={() => handleItemClick(item)}
                  sx={{
                    position: "relative",
                    display: "flex",
                    gap: 1.5,
                    px: 2.5,
                    py: 1.6,
                    cursor: "pointer",
                    backgroundColor: item.read ? "transparent" : "#FFF7E3",
                    borderBottom: "1px solid #F0E9DA",
                    transition: "background-color .15s",
                    "&:hover": { backgroundColor: "#F6EFDD" },
                    "&::before": item.read
                      ? {}
                      : {
                          content: '""',
                          position: "absolute",
                          left: 0,
                          top: 0,
                          bottom: 0,
                          width: 4,
                          backgroundColor: C.gold,
                        },
                  }}
                >
                  <Box
                    sx={{
                      width: 42,
                      height: 42,
                      flexShrink: 0,
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      borderRadius: "12px",
                      backgroundColor: meta.bg,
                      color: meta.color,
                    }}
                  >
                    <Icon fontSize="small" />
                  </Box>
                  <Box sx={{ minWidth: 0, flex: 1 }}>
                    <Box sx={{ display: "flex", justifyContent: "space-between", gap: 1 }}>
                      <Typography
                        sx={{
                          fontSize: 14,
                          fontWeight: item.read ? 600 : 800,
                          color: C.ink,
                        }}
                      >
                        {item.title}
                      </Typography>
                      <Typography
                        sx={{ fontSize: 12, color: C.mute, whiteSpace: "nowrap" }}
                      >
                        {timeAgo(item.createdAt)}
                      </Typography>
                    </Box>
                    <Typography
                      sx={{
                        fontSize: 13,
                        color: C.mute,
                        mt: 0.25,
                        display: "-webkit-box",
                        WebkitLineClamp: 2,
                        WebkitBoxOrient: "vertical",
                        overflow: "hidden",
                      }}
                    >
                      {item.message}
                    </Typography>
                  </Box>
                </Box>
              );
            })}
        </Box>

        <Divider />
        <Box
          component="button"
          type="button"
          onClick={() => {
            close();
            navigate("/admin/notifications");
          }}
          sx={{
            width: "100%",
            py: 1.5,
            border: "none",
            cursor: "pointer",
            fontFamily: "inherit",
            fontSize: 14,
            fontWeight: 800,
            color: C.teal,
            backgroundColor: "#fff",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            gap: 0.75,
            "&:hover": { backgroundColor: "#F6EFDD" },
          }}
        >
          View all notifications
          <ArrowForwardRoundedIcon sx={{ fontSize: 18 }} />
        </Box>
      </Popover>
    </>
  );
}

export default NotificationBell;
