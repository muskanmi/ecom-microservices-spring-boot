import { useCallback, useEffect, useState } from "react";
import {
  Alert,
  Box,
  Button,
  Chip,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import { CheckCircleRounded, RadioButtonUncheckedRounded } from "@mui/icons-material";

import { useAuth } from "../context/AuthContext";
import {
  downloadInvoice,
  getOrderReturns,
  getOrderTimeline,
  requestReturn,
} from "../api/orderApi";

const GREEN = "#16824A";
const RETURN_REASONS = [
  "Damaged or defective",
  "Wrong item received",
  "Not as described",
  "Size or fit issue",
  "Changed my mind",
];

const formatDateTime = (value) =>
  value
    ? new Date(value).toLocaleString("en-IN", {
        day: "numeric",
        month: "short",
        hour: "numeric",
        minute: "2-digit",
      })
    : "";

const STATUS_COLOR = { REQUESTED: "warning", REFUNDED: "success", REJECTED: "error" };
const STATUS_TEXT = {
  REQUESTED: "Waiting for seller",
  REFUNDED: "Approved and refunded",
  REJECTED: "Rejected",
};

/** Live tracking stepper plus return/refund request for one order. */
const OrderExtras = ({ order }) => {
  const { user } = useAuth();
  const token = localStorage.getItem("token");
  const userId = user?.id;
  const orderId = order?.id;

  const [steps, setSteps] = useState([]);
  const [returns, setReturns] = useState([]);
  const [reason, setReason] = useState(RETURN_REASONS[0]);
  const [details, setDetails] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    if (!userId || !orderId) return;
    try {
      const [t, r] = await Promise.all([
        getOrderTimeline(orderId, token, userId),
        getOrderReturns(orderId, token, userId),
      ]);
      setSteps(t.data);
      setReturns(r.data);
    } catch {
      /* the rest of the page still works without these extras */
    }
  }, [orderId, userId, token]);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    load();
  }, [load]);

  const submit = async () => {
    setBusy(true);
    setError("");
    try {
      await requestReturn(orderId, { reason, details }, token, userId);
      setDetails("");
      await load();
    } catch (e) {
      setError(e.response?.data?.message || e.response?.data?.error || "Could not send the return request.");
    } finally {
      setBusy(false);
    }
  };

  const canInvoice =
    order.status !== "PENDING_PAYMENT" &&
    !(order.status === "CANCELLED" && order.paymentStatus !== "REFUNDED");

  const getInvoice = async () => {
    try {
      await downloadInvoice(orderId, order.orderNumber, token, userId);
    } catch {
      setError("Could not download the invoice.");
    }
  };

  const canRequest =
    order.status === "DELIVERED" &&
    order.paymentStatus === "PAID" &&
    !returns.some((r) => r.status === "REQUESTED" || r.status === "REFUNDED");

  return (
    <Stack spacing={2} sx={{ mb: 3 }}>
      {canInvoice && (
        <Box>
          <Button variant="outlined" onClick={getInvoice}>
            Download invoice (PDF)
          </Button>
        </Box>
      )}

      {steps.length > 0 && (
        <Paper elevation={0} sx={{ p: 2.5, border: "1px solid #E5DDD0", borderRadius: 3 }}>
          <Typography sx={{ fontWeight: 800, fontSize: 16, mb: 2 }}>Track your order</Typography>
          <Stack spacing={0}>
            {steps.map((step, index) => (
              <Stack key={step.key} direction="row" spacing={1.5}>
                <Stack alignItems="center">
                  {step.done ? (
                    <CheckCircleRounded sx={{ color: GREEN }} />
                  ) : (
                    <RadioButtonUncheckedRounded sx={{ color: "#C9C3B6" }} />
                  )}
                  {index < steps.length - 1 && (
                    <Box
                      sx={{
                        width: 2,
                        flex: 1,
                        minHeight: 24,
                        bgcolor: steps[index + 1].done ? GREEN : "#E5DDD0",
                      }}
                    />
                  )}
                </Stack>
                <Box sx={{ pb: 2 }}>
                  <Typography
                    sx={{ fontWeight: step.current ? 800 : 600, color: step.done ? "#173F3D" : "#9A9486" }}
                  >
                    {step.label}
                  </Typography>
                  {(step.at || step.detail) && (
                    <Typography sx={{ fontSize: 12.5, color: "#756F64" }}>
                      {[formatDateTime(step.at), step.detail].filter(Boolean).join(" · ")}
                    </Typography>
                  )}
                </Box>
              </Stack>
            ))}
          </Stack>
        </Paper>
      )}

      {returns.map((r) => (
        <Alert key={r.id} severity={STATUS_COLOR[r.status] || "info"} icon={false}>
          <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 0.5 }}>
            <Typography sx={{ fontWeight: 800 }}>Return request</Typography>
            <Chip size="small" color={STATUS_COLOR[r.status]} label={STATUS_TEXT[r.status] || r.status} />
          </Stack>
          <Typography sx={{ fontSize: 13 }}>Reason: {r.reason}</Typography>
          {r.decisionNote && (
            <Typography sx={{ fontSize: 13 }}>Seller note: {r.decisionNote}</Typography>
          )}
          {r.status === "REFUNDED" && (
            <Typography sx={{ fontSize: 13 }}>
              Refund of Rs. {Number(r.refundAmount || 0).toLocaleString("en-IN")} has been started.
            </Typography>
          )}
        </Alert>
      ))}

      {canRequest && (
        <Paper elevation={0} sx={{ p: 2.5, border: "1px solid #E5DDD0", borderRadius: 3 }}>
          <Typography sx={{ fontWeight: 800, fontSize: 16, mb: 1.5 }}>Return this order</Typography>
          <TextField
            select
            fullWidth
            size="small"
            label="Reason"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            sx={{ mb: 1.5 }}
          >
            {RETURN_REASONS.map((item) => (
              <MenuItem key={item} value={item}>
                {item}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            fullWidth
            multiline
            minRows={2}
            size="small"
            label="Tell us more (optional)"
            value={details}
            onChange={(e) => setDetails(e.target.value)}
            slotProps={{ htmlInput: { maxLength: 1000 } }}
          />
          {error && (
            <Typography sx={{ color: "error.main", fontSize: 13, mt: 1 }}>{error}</Typography>
          )}
          <Button variant="contained" disabled={busy} onClick={submit} sx={{ mt: 1.5 }}>
            Request return and refund
          </Button>
          <Typography sx={{ fontSize: 12, color: "#756F64", mt: 1 }}>
            Returns are accepted within 7 days of delivery. The seller reviews your request.
          </Typography>
        </Paper>
      )}
    </Stack>
  );
};

export default OrderExtras;
