import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Alert,
  Box,
  Button,
  Chip,
  Container,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  Paper,
  Rating,
  Skeleton,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import {
  DeleteOutlined,
  EditOutlined,
  RateReviewOutlined,
  StarRounded,
  VerifiedOutlined,
} from "@mui/icons-material";
import { useNavigate } from "react-router-dom";

import { useAuth } from "../context/AuthContext";
import { deleteReview, getMyReviews, saveReview } from "../api/productApi";
import { getOrders } from "../api/orderApi";
import { getImageUrl, handleImageError } from "../utils/imageUrl";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  paper: "#FFFCF5",
  border: "#E5DDD0",
  muted: "#756F64",
  red: "#C83D3D",
};

const formatDate = (iso) =>
  iso
    ? new Date(iso).toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
      })
    : "";

const Thumb = ({ src, alt, size = 84 }) => (
  <Box
    sx={{
      width: size,
      height: size,
      flexShrink: 0,
      borderRadius: 2,
      overflow: "hidden",
      border: `1px solid ${COLORS.border}`,
      backgroundColor: "#FAF7F0",
    }}
  >
    <Box
      component="img"
      src={src ? getImageUrl(src) : "/placeholder-product.svg"}
      alt={alt}
      onError={handleImageError}
      sx={{ width: "100%", height: "100%", objectFit: "contain", p: 0.5 }}
    />
  </Box>
);

export default function MyReviewsPage() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const token = localStorage.getItem("token");

  const [reviews, setReviews] = useState([]);
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ rating: 5, title: "", comment: "" });
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState("");

  const load = useCallback(async () => {
    if (!user?.id) return;
    try {
      const [reviewResponse, orderResponse] = await Promise.all([
        getMyReviews(token),
        getOrders(token, user.id).catch(() => ({ data: [] })),
      ]);
      setReviews(reviewResponse.data || []);
      setOrders(orderResponse.data || []);
      setError("");
    } catch {
      setError("We could not load your reviews. Please try again.");
    } finally {
      setLoading(false);
    }
  }, [user, token]);

  useEffect(() => {
    const first = setTimeout(load, 0);
    return () => clearTimeout(first);
  }, [load]);

  // Delivered products the customer has not reviewed yet.
  const pending = useMemo(() => {
    const reviewed = new Set(reviews.map((review) => review.productId));
    const seen = new Set();
    const list = [];
    orders
      .filter((order) => String(order.status).toUpperCase() === "DELIVERED")
      .forEach((order) => {
        (order.items || []).forEach((item) => {
          if (reviewed.has(item.productId) || seen.has(item.productId)) return;
          seen.add(item.productId);
          list.push(item);
        });
      });
    return list;
  }, [orders, reviews]);

  const average = reviews.length
    ? (reviews.reduce((sum, r) => sum + r.rating, 0) / reviews.length).toFixed(1)
    : "0.0";

  const openEditor = (review) => {
    setEditing(review);
    setForm({
      rating: review.rating,
      title: review.title || "",
      comment: review.comment || "",
    });
    setFormError("");
  };

  const handleSave = async () => {
    if (!form.rating) {
      setFormError("Please choose a star rating.");
      return;
    }
    try {
      setSaving(true);
      await saveReview(
        editing.productId,
        {
          rating: form.rating,
          title: form.title.trim(),
          comment: form.comment.trim(),
          authorName: user?.name || "Customer",
        },
        token,
      );
      setEditing(null);
      await load();
    } catch {
      setFormError("Could not save your review. Please try again.");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (review) => {
    if (!window.confirm("Delete this review?")) return;
    try {
      await deleteReview(review.productId, review.id, token);
      setReviews((current) => current.filter((r) => r.id !== review.id));
    } catch {
      window.alert("Could not delete the review. Please try again.");
    }
  };

  const stats = [
    { label: "Reviews written", value: reviews.length },
    { label: "Average rating", value: average, star: true },
    { label: "Verified purchases", value: reviews.filter((r) => r.verifiedPurchase).length },
    { label: "Waiting for review", value: pending.length },
  ];

  return (
    <Container maxWidth="md" sx={{ py: { xs: 3, md: 5 } }}>
      <Typography sx={{ fontSize: 12, letterSpacing: "0.18em", color: COLORS.muted, fontWeight: 700 }}>
        MARKETPLACE · YOUR ACCOUNT
      </Typography>
      <Typography component="h1" sx={{ fontSize: { xs: 30, md: 40 }, fontWeight: 800, color: COLORS.ink }}>
        My Reviews
      </Typography>
      <Typography sx={{ color: COLORS.muted, mt: 0.5, mb: 3 }}>
        Everything you have said about products you bought. Your reviews help
        other shoppers decide.
      </Typography>

      <Box
        sx={{
          display: "grid",
          gap: 2,
          mb: 4,
          gridTemplateColumns: { xs: "repeat(2, 1fr)", md: "repeat(4, 1fr)" },
        }}
      >
        {stats.map((stat) => (
          <Paper
            key={stat.label}
            elevation={0}
            sx={{ p: 2.5, borderRadius: 3, border: `1px solid ${COLORS.border}`, backgroundColor: COLORS.paper }}
          >
            <Stack direction="row" spacing={0.5} alignItems="center">
              <Typography sx={{ fontSize: 30, fontWeight: 800, color: COLORS.ink }}>
                {stat.value}
              </Typography>
              {stat.star && <StarRounded sx={{ color: COLORS.gold }} />}
            </Stack>
            <Typography sx={{ color: COLORS.muted, fontSize: 14 }}>{stat.label}</Typography>
          </Paper>
        ))}
      </Box>

      {error && (
        <Alert severity="error" sx={{ mb: 3 }} action={<Button color="inherit" size="small" onClick={load}>Retry</Button>}>
          {error}
        </Alert>
      )}

      {/* Waiting for review */}
      {!loading && pending.length > 0 && (
        <Box sx={{ mb: 4 }}>
          <Typography sx={{ mb: 1.25, fontSize: 12, fontWeight: 800, letterSpacing: "0.16em", textTransform: "uppercase", color: COLORS.muted }}>
            Waiting for your review
          </Typography>
          <Stack spacing={1.5}>
            {pending.map((item) => (
              <Paper
                key={item.productId}
                elevation={0}
                sx={{
                  p: 2,
                  display: "flex",
                  alignItems: "center",
                  gap: 2,
                  borderRadius: 3,
                  border: "1px solid #F0D9A0",
                  backgroundColor: "#FFF9EA",
                }}
              >
                <Thumb src={item.productImage} alt={item.productName} size={64} />
                <Box sx={{ flex: 1, minWidth: 0 }}>
                  <Typography noWrap sx={{ fontWeight: 700 }}>{item.productName}</Typography>
                  <Typography sx={{ fontSize: 13, color: COLORS.muted }}>Delivered · How was it?</Typography>
                </Box>
                <Button
                  variant="contained"
                  startIcon={<RateReviewOutlined />}
                  onClick={() => navigate(`/products/${item.productId}`)}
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
                  Write review
                </Button>
              </Paper>
            ))}
          </Stack>
        </Box>
      )}

      {loading && (
        <Stack spacing={2}>
          {[0, 1, 2].map((i) => (
            <Skeleton key={i} variant="rounded" height={140} sx={{ borderRadius: 3 }} />
          ))}
        </Stack>
      )}

      {!loading && !error && reviews.length === 0 && (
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
              backgroundColor: "#FFF4D8",
              color: "#B7791F",
            }}
          >
            <RateReviewOutlined sx={{ fontSize: 36 }} />
          </Box>
          <Typography sx={{ fontSize: 20, fontWeight: 800, color: COLORS.ink }}>
            You have not reviewed anything yet
          </Typography>
          <Typography sx={{ color: COLORS.muted, mt: 0.5, mb: 3 }}>
            After an order is delivered you can rate the product here or on its page.
          </Typography>
          <Button
            variant="contained"
            onClick={() => navigate("/orders")}
            sx={{
              textTransform: "none",
              fontWeight: 700,
              borderRadius: 2,
              backgroundColor: COLORS.ink,
              color: "#FFFFFF",
              boxShadow: "none",
              "&:hover": { backgroundColor: "#103331", boxShadow: "none" },
            }}
          >
            View my orders
          </Button>
        </Paper>
      )}

      {!loading && reviews.length > 0 && (
        <>
          <Typography sx={{ mb: 1.25, fontSize: 12, fontWeight: 800, letterSpacing: "0.16em", textTransform: "uppercase", color: COLORS.muted }}>
            Your reviews
          </Typography>
          <Stack spacing={2}>
            {reviews.map((review) => (
              <Paper
                key={review.id}
                elevation={0}
                sx={{ p: 2.5, borderRadius: 3, border: `1px solid ${COLORS.border}`, backgroundColor: "#FFFFFF" }}
              >
                <Stack direction="row" spacing={2}>
                  <Box onClick={() => navigate(`/products/${review.productId}`)} sx={{ cursor: "pointer" }}>
                    <Thumb src={review.productImage} alt={review.productName} />
                  </Box>

                  <Box sx={{ flex: 1, minWidth: 0 }}>
                    <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1}>
                      <Box sx={{ minWidth: 0 }}>
                        <Typography
                          onClick={() => navigate(`/products/${review.productId}`)}
                          sx={{ fontWeight: 800, color: COLORS.ink, cursor: "pointer", "&:hover": { textDecoration: "underline" } }}
                          noWrap
                        >
                          {review.productName}
                        </Typography>
                        <Stack direction="row" spacing={1} alignItems="center" sx={{ mt: 0.25, flexWrap: "wrap" }}>
                          <Rating value={review.rating} readOnly size="small" />
                          {review.verifiedPurchase && (
                            <Chip
                              size="small"
                              icon={<VerifiedOutlined />}
                              label="Verified purchase"
                              sx={{ height: 22, fontWeight: 700, color: "#16824A", backgroundColor: "#E9F6EF", "& .MuiChip-icon": { color: "#16824A" } }}
                            />
                          )}
                        </Stack>
                      </Box>

                      <Box sx={{ whiteSpace: "nowrap" }}>
                        <IconButton aria-label="Edit review" onClick={() => openEditor(review)} sx={{ color: COLORS.ink }}>
                          <EditOutlined />
                        </IconButton>
                        <IconButton aria-label="Delete review" onClick={() => handleDelete(review)} sx={{ color: COLORS.red }}>
                          <DeleteOutlined />
                        </IconButton>
                      </Box>
                    </Stack>

                    {review.title && (
                      <Typography sx={{ fontWeight: 700, mt: 1 }}>{review.title}</Typography>
                    )}
                    {review.comment && (
                      <Typography sx={{ color: "#4A453D", mt: 0.5, whiteSpace: "pre-line" }}>
                        {review.comment}
                      </Typography>
                    )}
                    <Typography sx={{ fontSize: 12.5, color: COLORS.muted, mt: 1.25 }}>
                      Reviewed on {formatDate(review.createdAt)}
                      {review.updatedAt && review.updatedAt !== review.createdAt
                        ? ` · Edited ${formatDate(review.updatedAt)}`
                        : ""}
                    </Typography>
                  </Box>
                </Stack>
              </Paper>
            ))}
          </Stack>
        </>
      )}

      {/* Edit dialog */}
      <Dialog open={Boolean(editing)} onClose={() => setEditing(null)} fullWidth maxWidth="sm" PaperProps={{ sx: { borderRadius: 3 } }}>
        <DialogTitle sx={{ fontWeight: 800, color: COLORS.ink }}>
          Edit your review
          <Typography sx={{ fontSize: 14, color: COLORS.muted, fontWeight: 500 }}>
            {editing?.productName}
          </Typography>
        </DialogTitle>
        <DialogContent>
          <Stack spacing={2.5} sx={{ pt: 1 }}>
            <Box>
              <Typography sx={{ fontWeight: 700, mb: 0.5 }}>Your rating</Typography>
              <Rating
                size="large"
                value={form.rating}
                onChange={(_, value) => setForm((f) => ({ ...f, rating: value }))}
              />
            </Box>
            <TextField
              label="Headline"
              value={form.title}
              onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
              inputProps={{ maxLength: 120 }}
              fullWidth
            />
            <TextField
              label="Your review"
              value={form.comment}
              onChange={(e) => setForm((f) => ({ ...f, comment: e.target.value }))}
              inputProps={{ maxLength: 2000 }}
              helperText={`${form.comment.length}/2000`}
              multiline
              minRows={4}
              fullWidth
            />
            {formError && <Alert severity="error">{formError}</Alert>}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2.5 }}>
          <Button onClick={() => setEditing(null)} sx={{ textTransform: "none", fontWeight: 700, color: COLORS.ink }}>
            Cancel
          </Button>
          <Button
            variant="contained"
            onClick={handleSave}
            disabled={saving}
            sx={{
              textTransform: "none",
              fontWeight: 700,
              borderRadius: 2,
              px: 3,
              backgroundColor: COLORS.ink,
              color: "#FFFFFF",
              boxShadow: "none",
              "&:hover": { backgroundColor: "#103331", boxShadow: "none" },
            }}
          >
            {saving ? "Saving..." : "Save changes"}
          </Button>
        </DialogActions>
      </Dialog>
    </Container>
  );
}
