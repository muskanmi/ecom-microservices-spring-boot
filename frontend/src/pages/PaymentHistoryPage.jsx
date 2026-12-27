import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Alert,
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
  AccountBalanceWalletOutlined,
  CreditCardOutlined,
  ChevronRightRounded,
  LockOutlined,
  PaymentsOutlined,
  ReplayRounded,
  ShieldOutlined,
  UpdateRounded,
  VerifiedUserOutlined,
} from "@mui/icons-material";
import { useNavigate } from "react-router-dom";

import { useAuth } from "../context/AuthContext";
import { getOrders } from "../api/orderApi";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  paper: "#FFFCF5",
  border: "#E5DDD0",
  muted: "#756F64",
};

const STATUS = {
  PAID: { label: "Paid", color: "#16824A", bg: "#E9F6EF" },
  PENDING: { label: "Payment pending", color: "#B7791F", bg: "#FFF4D8" },
  REFUNDED: { label: "Refunded", color: "#6C47B8", bg: "#F2ECFF" },
  FAILED: { label: "Failed", color: "#C83D3D", bg: "#FFF0F0" },
  CANCELLED: { label: "Cancelled", color: "#756F64", bg: "#F1EEE7" },
};

const FILTERS = [
  { key: "ALL", label: "All" },
  { key: "PAID", label: "Paid" },
  { key: "PENDING", label: "Pending" },
  { key: "REFUNDED", label: "Refunded" },
];

const money = (value) =>
  `₹${Number(value || 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;

const formatDate = (iso) =>
  iso
    ? new Date(iso).toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
      })
    : "";

const normalize = (order) => String(order.paymentStatus || "PENDING").toUpperCase();

export default function PaymentHistoryPage() {
  const navigate = useNavigate();
  const { user } = useAuth();

  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [filter, setFilter] = useState("ALL");

  const load = useCallback(async () => {
    if (!user?.id) return;
    try {
      const token = localStorage.getItem("token");
      const response = await getOrders(token, user.id);
      setOrders(response.data || []);
      setError("");
    } catch {
      setError("We could not load your payments. Please try again.");
    } finally {
      setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    const first = setTimeout(load, 0);
    return () => clearTimeout(first);
  }, [load]);

  const totals = useMemo(() => {
    const sum = (status) =>
      orders
        .filter((order) => normalize(order) === status)
        .reduce((total, order) => total + Number(order.totalAmount || 0), 0);
    return {
      paid: sum("PAID"),
      refunded: sum("REFUNDED"),
      pending: sum("PENDING"),
      pendingCount: orders.filter((order) => normalize(order) === "PENDING" && String(order.status).toUpperCase() !== "CANCELLED").length,
    };
  }, [orders]);

  const visible = useMemo(
    () => (filter === "ALL" ? orders : orders.filter((order) => normalize(order) === filter)),
    [orders, filter],
  );

  const summary = [
    { label: "Total paid", value: money(totals.paid), Icon: PaymentsOutlined, bg: "#E9F6EF", color: "#16824A" },
    { label: "Refunded to you", value: money(totals.refunded), Icon: ReplayRounded, bg: "#F2ECFF", color: "#6C47B8" },
    { label: "Awaiting payment", value: money(totals.pending), Icon: UpdateRounded, bg: "#FFF4D8", color: "#B7791F" },
  ];

  const methods = [
    {
      title: "Cards, Wallets & more with Stripe",
      text: "Pay with debit or credit cards on Stripe's secure payment page.",
      Icon: CreditCardOutlined,
    },
    {
      title: "UPI, Netbanking & Cards with Razorpay",
      text: "Pay with UPI apps, netbanking or cards through Razorpay checkout.",
      Icon: AccountBalanceWalletOutlined,
    },
  ];

  const security = [
    { title: "We never store your card", text: "Card and UPI details are entered with Stripe or Razorpay and never saved in our database.", Icon: LockOutlined },
    { title: "Refunds go back to the source", text: "Cancelled paid orders and approved returns are refunded to the method you paid with.", Icon: ReplayRounded },
    { title: "Every payment is verified", text: "An order is confirmed only after the payment provider confirms your payment.", Icon: VerifiedUserOutlined },
  ];

  return (
    <Container maxWidth="md" sx={{ py: { xs: 3, md: 5 } }}>
      <Typography sx={{ fontSize: 12, letterSpacing: "0.18em", color: COLORS.muted, fontWeight: 700 }}>
        MARKETPLACE · YOUR ACCOUNT
      </Typography>
      <Typography component="h1" sx={{ fontSize: { xs: 30, md: 40 }, fontWeight: 800, color: COLORS.ink }}>
        Payment History
      </Typography>
      <Typography sx={{ color: COLORS.muted, mt: 0.5, mb: 3 }}>
        Everything you have paid, refunds and orders still waiting for payment.
      </Typography>

      {error && (
        <Alert severity="error" sx={{ mb: 3 }} action={<Button color="inherit" size="small" onClick={load}>Retry</Button>}>
          {error}
        </Alert>
      )}

      {/* Pending banner */}
      {!loading && totals.pendingCount > 0 && (
        <Paper
          elevation={0}
          sx={{
            mb: 3,
            p: 2.5,
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: 2,
            flexWrap: "wrap",
            borderRadius: 3,
            border: "1px solid #F0D9A0",
            backgroundColor: "#FFF9EA",
          }}
        >
          <Box>
            <Typography sx={{ fontWeight: 800, color: COLORS.ink }}>
              {totals.pendingCount} order{totals.pendingCount > 1 ? "s" : ""} waiting for payment
            </Typography>
            <Typography sx={{ color: COLORS.muted, fontSize: 14 }}>
              Complete the payment to confirm {totals.pendingCount > 1 ? "them" : "it"}.
            </Typography>
          </Box>
          <Button
            variant="contained"
            onClick={() => setFilter("PENDING")}
            sx={{
              textTransform: "none",
              fontWeight: 800,
              borderRadius: 2,
              backgroundColor: COLORS.gold,
              color: "#2C271F",
              boxShadow: "none",
              "&:hover": { backgroundColor: "#D59418", boxShadow: "none" },
            }}
          >
            Review pending
          </Button>
        </Paper>
      )}

      {/* Summary */}
      <Box sx={{ display: "grid", gap: 2, mb: 4, gridTemplateColumns: { xs: "1fr", sm: "repeat(3, 1fr)" } }}>
        {summary.map(({ label, value, Icon, bg, color }) => (
          <Paper
            key={label}
            elevation={0}
            sx={{ p: 2.5, borderRadius: 3, border: `1px solid ${COLORS.border}`, backgroundColor: "#FFFFFF" }}
          >
            <Box
              sx={{
                width: 40,
                height: 40,
                mb: 1.5,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                borderRadius: 2,
                backgroundColor: bg,
                color,
              }}
            >
              <Icon fontSize="small" />
            </Box>
            {loading ? (
              <Skeleton width="70%" height={36} />
            ) : (
              <Typography sx={{ fontSize: 26, fontWeight: 800, color: COLORS.ink }}>{value}</Typography>
            )}
            <Typography sx={{ color: COLORS.muted, fontSize: 14 }}>{label}</Typography>
          </Paper>
        ))}
      </Box>

      {/* History */}
      <Typography sx={{ mb: 1.25, fontSize: 12, fontWeight: 800, letterSpacing: "0.16em", textTransform: "uppercase", color: COLORS.muted }}>
        Payment history
      </Typography>

      <Stack direction="row" spacing={1} sx={{ mb: 2, flexWrap: "wrap", rowGap: 1 }}>
        {FILTERS.map((f) => {
          const active = filter === f.key;
          return (
            <Chip
              key={f.key}
              clickable
              onClick={() => setFilter(f.key)}
              label={f.label}
              sx={{
                fontWeight: 700,
                color: active ? "#FFFFFF" : COLORS.ink,
                backgroundColor: active ? COLORS.ink : "#FFFFFF",
                border: `1px solid ${active ? COLORS.ink : COLORS.border}`,
                "&:hover": { backgroundColor: active ? COLORS.ink : "#F4EEDF" },
              }}
            />
          );
        })}
      </Stack>

      {loading && (
        <Stack spacing={1.5}>
          {[0, 1, 2].map((i) => (
            <Skeleton key={i} variant="rounded" height={78} sx={{ borderRadius: 3 }} />
          ))}
        </Stack>
      )}

      {!loading && visible.length === 0 && (
        <Paper
          elevation={0}
          sx={{ p: 5, textAlign: "center", borderRadius: 4, border: `1px dashed ${COLORS.border}`, backgroundColor: COLORS.paper }}
        >
          <PaymentsOutlined sx={{ fontSize: 40, color: COLORS.ink }} />
          <Typography sx={{ fontSize: 18, fontWeight: 800, color: COLORS.ink, mt: 1 }}>
            No payments to show
          </Typography>
          <Typography sx={{ color: COLORS.muted }}>
            {filter === "ALL" ? "Your payments will appear here after your first order." : "Nothing matches this filter."}
          </Typography>
        </Paper>
      )}

      <Stack spacing={1.5}>
        {!loading &&
          visible.map((order) => {
            const status = STATUS[normalize(order)] || STATUS.PENDING;
            const needsPayment =
              normalize(order) === "PENDING" && String(order.status).toUpperCase() !== "CANCELLED";

            return (
              <Paper
                key={order.id}
                elevation={0}
                onClick={() => navigate(`/orders/${order.id}`)}
                sx={{
                  p: 2,
                  display: "flex",
                  alignItems: "center",
                  gap: 2,
                  cursor: "pointer",
                  borderRadius: 3,
                  border: `1px solid ${COLORS.border}`,
                  backgroundColor: "#FFFFFF",
                  transition: "transform .15s, box-shadow .15s",
                  "&:hover": { transform: "translateY(-2px)", boxShadow: "0 8px 22px rgba(23,63,61,0.12)" },
                }}
              >
                <Box sx={{ flex: 1, minWidth: 0 }}>
                  <Typography sx={{ fontWeight: 800, color: COLORS.ink }} noWrap>
                    {order.orderNumber || `Order #${order.id}`}
                  </Typography>
                  <Typography sx={{ fontSize: 13, color: COLORS.muted }}>
                    {formatDate(order.createdAt)} · {(order.items || []).length} item
                    {(order.items || []).length === 1 ? "" : "s"}
                  </Typography>
                </Box>

                <Chip
                  size="small"
                  label={status.label}
                  sx={{ fontWeight: 800, color: status.color, backgroundColor: status.bg }}
                />

                <Typography sx={{ fontWeight: 800, minWidth: 96, textAlign: "right" }}>
                  {money(order.totalAmount)}
                </Typography>

                {needsPayment ? (
                  <Button
                    size="small"
                    variant="contained"
                    onClick={(event) => {
                      event.stopPropagation();
                      navigate(`/orders/${order.id}`);
                    }}
                    sx={{
                      textTransform: "none",
                      fontWeight: 800,
                      borderRadius: 2,
                      backgroundColor: COLORS.gold,
                      color: "#2C271F",
                      boxShadow: "none",
                      "&:hover": { backgroundColor: "#D59418", boxShadow: "none" },
                    }}
                  >
                    Pay now
                  </Button>
                ) : (
                  <ChevronRightRounded sx={{ color: "#B0A58F" }} />
                )}
              </Paper>
            );
          })}
      </Stack>

      {/* How you can pay */}
      <Typography sx={{ mt: 5, mb: 1.25, fontSize: 12, fontWeight: 800, letterSpacing: "0.16em", textTransform: "uppercase", color: COLORS.muted }}>
        How you can pay
      </Typography>
      <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "repeat(2, 1fr)" } }}>
        {methods.map(({ title, text, Icon }) => (
          <Paper key={title} elevation={0} sx={{ p: 2.5, borderRadius: 3, border: `1px solid ${COLORS.border}`, backgroundColor: COLORS.paper }}>
            <Stack direction="row" spacing={2}>
              <Box sx={{ width: 44, height: 44, flexShrink: 0, display: "flex", alignItems: "center", justifyContent: "center", borderRadius: 2, backgroundColor: "#E6F1EE", color: COLORS.ink }}>
                <Icon />
              </Box>
              <Box>
                <Typography sx={{ fontWeight: 800, color: COLORS.ink }}>{title}</Typography>
                <Typography sx={{ fontSize: 14, color: COLORS.muted, mt: 0.25 }}>{text}</Typography>
              </Box>
            </Stack>
          </Paper>
        ))}
      </Box>
      <Typography sx={{ fontSize: 13, color: COLORS.muted, mt: 1.5 }}>
        You pick the method on the payment screen at checkout, so there is nothing to save here.
      </Typography>

      {/* Security */}
      <Paper
        elevation={0}
        sx={{
          mt: 4,
          p: { xs: 3, md: 4 },
          borderRadius: 4,
          color: "#FFFFFF",
          background: "linear-gradient(135deg, #173F3D 0%, #25605B 100%)",
        }}
      >
        <Stack direction="row" spacing={1.25} alignItems="center" sx={{ mb: 2.5 }}>
          <ShieldOutlined />
          <Typography sx={{ fontSize: 20, fontWeight: 800 }}>Your payments are protected</Typography>
        </Stack>
        <Box sx={{ display: "grid", gap: 2.5, gridTemplateColumns: { xs: "1fr", md: "repeat(3, 1fr)" } }}>
          {security.map(({ title, text, Icon }) => (
            <Box key={title}>
              <Icon sx={{ color: COLORS.gold, mb: 0.5 }} />
              <Typography sx={{ fontWeight: 800 }}>{title}</Typography>
              <Typography sx={{ fontSize: 14, opacity: 0.85, mt: 0.25 }}>{text}</Typography>
            </Box>
          ))}
        </Box>
      </Paper>
    </Container>
  );
}
