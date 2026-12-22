import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import DoneAllRoundedIcon from "@mui/icons-material/DoneAllRounded";
import NotificationsNoneOutlinedIcon from "@mui/icons-material/NotificationsNoneOutlined";
import ChevronRightRoundedIcon from "@mui/icons-material/ChevronRightRounded";

import {
  NOTIFICATIONS_CHANGED,
  announceNotificationsChanged,
  getNotifications,
  markAllNotificationsRead,
  markNotificationsRead,
} from "../services/notificationApi";
import { TYPE_META, dayGroup, timeAgo } from "../components/notificationMeta";

const FILTERS = [
  { key: "ALL", label: "All" },
  { key: "UNREAD", label: "Unread" },
  { key: "ORDER", label: "Orders" },
  { key: "RETURN", label: "Returns" },
  { key: "STOCK", label: "Stock" },
];

const POLL_MS = 30000;

function Notifications() {
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [filter, setFilter] = useState("ALL");

  const load = useCallback(async () => {
    try {
      const { data } = await getNotifications({ limit: 200 });
      setItems(data?.items ?? []);
      setError("");
    } catch {
      setError("Unable to load notifications. Please try again.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const first = setTimeout(load, 0);
    const timer = setInterval(load, POLL_MS);
    window.addEventListener(NOTIFICATIONS_CHANGED, load);
    return () => {
      clearTimeout(first);
      clearInterval(timer);
      window.removeEventListener(NOTIFICATIONS_CHANGED, load);
    };
  }, [load]);

  const unread = items.filter((n) => !n.read).length;
  const countOf = (type) => items.filter((n) => n.type === type).length;

  const visible = useMemo(() => {
    if (filter === "ALL") return items;
    if (filter === "UNREAD") return items.filter((n) => !n.read);
    return items.filter((n) => n.type === filter);
  }, [items, filter]);

  const groups = useMemo(() => {
    const map = new Map();
    visible.forEach((item) => {
      const label = dayGroup(item.createdAt);
      if (!map.has(label)) map.set(label, []);
      map.get(label).push(item);
    });
    // Stock alerts need action, so they come first.
    return [...map.entries()].sort(([a], [b]) =>
      a === "Inventory alerts" ? -1 : b === "Inventory alerts" ? 1 : 0
    );
  }, [visible]);

  const open = async (item) => {
    if (!item.read) {
      setItems((current) =>
        current.map((n) => (n.key === item.key ? { ...n, read: true } : n))
      );
      try {
        await markNotificationsRead([item.key]);
        announceNotificationsChanged();
      } catch {
        /* shows as unread again on next refresh */
      }
    }
    navigate(item.link);
  };

  const markAll = async () => {
    setItems((current) => current.map((n) => ({ ...n, read: true })));
    try {
      await markAllNotificationsRead();
      announceNotificationsChanged();
    } catch {
      load();
    }
  };

  const stats = [
    { label: "Unread", value: unread, accent: "#E4A93B", bg: "#FFF7E3" },
    { label: "Orders", value: countOf("ORDER"), accent: TYPE_META.ORDER.color, bg: TYPE_META.ORDER.bg },
    { label: "Returns", value: countOf("RETURN"), accent: TYPE_META.RETURN.color, bg: TYPE_META.RETURN.bg },
    { label: "Stock alerts", value: countOf("STOCK"), accent: TYPE_META.STOCK.color, bg: TYPE_META.STOCK.bg },
  ];

  return (
    <div className="space-y-7">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-[11px] font-bold tracking-[0.22em] text-[#8A806D]">
            SELLER CONSOLE / ACTIVITY
          </p>
          <h1 className="mt-2 text-3xl font-bold text-[#173F3D]">
            Notifications
          </h1>
          <p className="mt-1 text-sm text-[#756F64]">
            New orders for your products, return requests and stock alerts in
            one place.
          </p>
        </div>

        <button
          type="button"
          onClick={markAll}
          disabled={unread === 0}
          className="inline-flex items-center gap-2 rounded-full bg-[#173F3D] px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-[#0F2E2C] disabled:cursor-not-allowed disabled:opacity-40"
        >
          <DoneAllRoundedIcon sx={{ fontSize: 18 }} />
          Mark all as read
        </button>
      </div>

      {/* Summary cards */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {stats.map((stat) => (
          <div
            key={stat.label}
            className="rounded-2xl border border-[#E7DDCC] bg-white p-5 shadow-[0_1px_0_rgba(23,63,61,0.03)]"
          >
            <div
              className="mb-3 h-1.5 w-10 rounded-full"
              style={{ backgroundColor: stat.accent }}
            />
            <p className="text-3xl font-bold text-[#173F3D]">{stat.value}</p>
            <p className="mt-1 text-sm text-[#756F64]">{stat.label}</p>
          </div>
        ))}
      </div>

      {/* Filters */}
      <div className="flex flex-wrap gap-2">
        {FILTERS.map((f) => (
          <button
            key={f.key}
            type="button"
            onClick={() => setFilter(f.key)}
            className={`rounded-full border px-4 py-2 text-sm font-semibold transition ${
              filter === f.key
                ? "border-[#173F3D] bg-[#173F3D] text-white"
                : "border-[#E7DDCC] bg-white text-[#52615B] hover:border-[#173F3D] hover:text-[#173F3D]"
            }`}
          >
            {f.label}
            {f.key === "UNREAD" && unread > 0 && (
              <span className="ml-2 rounded-full bg-[#E4A93B] px-2 py-0.5 text-xs font-bold text-[#173F3D]">
                {unread}
              </span>
            )}
          </button>
        ))}
      </div>

      {error && (
        <div className="rounded-xl bg-red-50 p-4 text-sm text-red-700">
          {error}{" "}
          <button type="button" onClick={load} className="font-semibold underline">
            Retry
          </button>
        </div>
      )}

      {loading && (
        <div className="space-y-3">
          {[0, 1, 2, 3].map((i) => (
            <div
              key={i}
              className="h-[88px] animate-pulse rounded-2xl border border-[#E7DDCC] bg-white"
            />
          ))}
        </div>
      )}

      {!loading && !error && visible.length === 0 && (
        <div className="rounded-2xl border border-dashed border-[#D9CFB9] bg-white px-6 py-16 text-center">
          <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-[#E6F1EE] text-[#173F3D]">
            <NotificationsNoneOutlinedIcon sx={{ fontSize: 32 }} />
          </div>
          <p className="text-lg font-bold text-[#173F3D]">
            {filter === "UNREAD" ? "No unread notifications" : "Nothing here yet"}
          </p>
          <p className="mt-1 text-sm text-[#756F64]">
            When a customer orders one of your products, you will see it here.
          </p>
        </div>
      )}

      {/* Grouped list */}
      {!loading &&
        groups.map(([label, group]) => (
          <section key={label}>
            <h2 className="mb-3 text-xs font-bold uppercase tracking-[0.18em] text-[#8A806D]">
              {label}
            </h2>
            <div className="space-y-3">
              {group.map((item) => {
                const meta = TYPE_META[item.type] || TYPE_META.ORDER;
                const Icon = meta.Icon;
                return (
                  <button
                    key={item.key}
                    type="button"
                    onClick={() => open(item)}
                    className={`group relative flex w-full items-center gap-4 overflow-hidden rounded-2xl border p-4 text-left transition hover:-translate-y-0.5 hover:shadow-md ${
                      item.read
                        ? "border-[#E7DDCC] bg-white"
                        : "border-[#F0D9A0] bg-[#FFF9EA]"
                    }`}
                  >
                    {!item.read && (
                      <span className="absolute inset-y-0 left-0 w-1 bg-[#E4A93B]" />
                    )}
                    <span
                      className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl"
                      style={{ backgroundColor: meta.bg, color: meta.color }}
                    >
                      <Icon />
                    </span>

                    <span className="min-w-0 flex-1">
                      <span className="flex flex-wrap items-center gap-2">
                        <span
                          className={`text-[15px] text-[#27231E] ${
                            item.read ? "font-semibold" : "font-extrabold"
                          }`}
                        >
                          {item.title}
                        </span>
                        <span
                          className="rounded-full px-2 py-0.5 text-[11px] font-bold"
                          style={{ backgroundColor: meta.bg, color: meta.color }}
                        >
                          {meta.label}
                        </span>
                        {!item.read && (
                          <span className="rounded-full bg-[#E4A93B] px-2 py-0.5 text-[11px] font-bold text-[#173F3D]">
                            NEW
                          </span>
                        )}
                      </span>
                      <span className="mt-1 block truncate text-sm text-[#756F64]">
                        {item.message}
                      </span>
                    </span>

                    <span className="hidden shrink-0 text-right sm:block">
                      <span className="block text-xs text-[#8A806D]">
                        {timeAgo(item.createdAt)}
                      </span>
                    </span>
                    <ChevronRightRoundedIcon
                      className="text-[#B0A58F] transition group-hover:translate-x-1"
                    />
                  </button>
                );
              })}
            </div>
          </section>
        ))}
    </div>
  );
}

export default Notifications;
