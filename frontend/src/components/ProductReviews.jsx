import { useCallback, useEffect, useState } from "react";
import {
  Box,
  Button,
  LinearProgress,
  Rating,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import { VerifiedOutlined } from "@mui/icons-material";

import { deleteReview, getReviews, saveReview } from "../api/productApi";
import { useAuth } from "../context/AuthContext";
import AiReviewSummary from "./AiReviewSummary";

const GOLD = "#E9A719";

const formatDate = (value) =>
  value
    ? new Date(value).toLocaleDateString("en-IN", {
        day: "numeric",
        month: "short",
        year: "numeric",
      })
    : "";

/**
 * Ratings summary + review list + write/edit form for one product.
 * `onSummary` lets the page header show the real average and count.
 */
const ProductReviews = ({ productId, onSummary }) => {
  const { user } = useAuth();
  const token = localStorage.getItem("token");

  const [data, setData] = useState(null);
  const [rating, setRating] = useState(0);
  const [title, setTitle] = useState("");
  const [comment, setComment] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    try {
      const res = await getReviews(productId, token);
      setData(res.data);
      onSummary?.({ average: res.data.average, count: res.data.count });

      const mine = res.data.reviews.find((r) => r.mine);
      if (mine) {
        setRating(mine.rating);
        setTitle(mine.title || "");
        setComment(mine.comment || "");
      }
    } catch {
      setData({ average: 0, count: 0, distribution: {}, reviews: [] });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [productId, token]);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    load();
  }, [load]);

  const mine = data?.reviews.find((r) => r.mine);

  const submit = async () => {
    if (!rating) {
      setError("Please choose a star rating.");
      return;
    }
    setSaving(true);
    setError("");
    try {
      await saveReview(
        productId,
        { rating, title, comment, authorName: user?.name },
        token,
      );
      await load();
    } catch (e) {
      setError(e.response?.data?.message || "Could not save your review.");
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    try {
      await deleteReview(productId, mine.id, token);
      setRating(0);
      setTitle("");
      setComment("");
      await load();
    } catch {
      setError("Could not delete your review.");
    }
  };

  if (!data) return null;

  return (
    <Box id="reviews" sx={{ mt: 6 }}>
      <Typography sx={{ fontSize: 20, fontWeight: 800, color: "#273A3A", mb: 2 }}>
        Customer reviews
      </Typography>

      <Stack direction={{ xs: "column", md: "row" }} spacing={4}>
        {/* Summary */}
        <Box sx={{ minWidth: 240 }}>
          <Stack direction="row" alignItems="baseline" spacing={1}>
            <Typography sx={{ fontSize: 44, fontWeight: 800, color: "#273A3A" }}>
              {data.count ? data.average.toFixed(1) : "–"}
            </Typography>
            <Typography sx={{ color: "#7C807B", fontSize: 13 }}>
              out of 5
            </Typography>
          </Stack>
          <Rating
            value={data.average}
            precision={0.1}
            readOnly
            sx={{ "& .MuiRating-iconFilled": { color: GOLD } }}
          />
          <Typography sx={{ color: "#7C807B", fontSize: 12, mb: 1.5 }}>
            {data.count} {data.count === 1 ? "review" : "reviews"}
          </Typography>

          {[5, 4, 3, 2, 1].map((star) => {
            const n = data.distribution?.[star] || 0;
            const pct = data.count ? (n / data.count) * 100 : 0;
            return (
              <Stack key={star} direction="row" alignItems="center" spacing={1} sx={{ mb: 0.6 }}>
                <Typography sx={{ fontSize: 12, width: 28 }}>{star} ★</Typography>
                <LinearProgress
                  variant="determinate"
                  value={pct}
                  sx={{
                    flex: 1,
                    height: 8,
                    borderRadius: 4,
                    bgcolor: "#EEF0EA",
                    "& .MuiLinearProgress-bar": { bgcolor: GOLD },
                  }}
                />
                <Typography sx={{ fontSize: 12, width: 22, textAlign: "right" }}>
                  {n}
                </Typography>
              </Stack>
            );
          })}
        </Box>

        <Box sx={{ flex: 1 }}>
          <AiReviewSummary productId={productId} reviewCount={data.count} />

          {/* Write / edit */}
          {user ? (
            <Box sx={{ border: "1px solid #E5E7E0", borderRadius: 2, p: 2, mb: 3 }}>
              <Typography sx={{ fontWeight: 700, fontSize: 14, mb: 1 }}>
                {mine ? "Your review" : "Write a review"}
              </Typography>
              <Rating
                value={rating}
                onChange={(_, v) => setRating(v || 0)}
                sx={{ mb: 1, "& .MuiRating-iconFilled": { color: GOLD } }}
              />
              <TextField
                fullWidth
                size="small"
                placeholder="Headline (optional)"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                slotProps={{ htmlInput: { maxLength: 120 } }}
                sx={{ mb: 1 }}
              />
              <TextField
                fullWidth
                multiline
                minRows={3}
                size="small"
                placeholder="What did you like or dislike?"
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                slotProps={{ htmlInput: { maxLength: 2000 } }}
              />
              {error && (
                <Typography sx={{ color: "error.main", fontSize: 12, mt: 1 }}>
                  {error}
                </Typography>
              )}
              <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
                <Button variant="contained" disabled={saving} onClick={submit}>
                  {mine ? "Update review" : "Submit review"}
                </Button>
                {mine && (
                  <Button color="error" onClick={remove}>
                    Delete
                  </Button>
                )}
              </Stack>
            </Box>
          ) : (
            <Typography sx={{ color: "#7C807B", fontSize: 13, mb: 3 }}>
              Log in to write a review.
            </Typography>
          )}

          {/* List */}
          {data.reviews.length === 0 && (
            <Typography sx={{ color: "#7C807B", fontSize: 13 }}>
              No reviews yet. Be the first to share your experience.
            </Typography>
          )}
          {data.reviews.map((r) => (
            <Box key={r.id} sx={{ py: 2, borderTop: "1px solid #EEF0EA" }}>
              <Stack direction="row" alignItems="center" spacing={1} sx={{ mb: 0.5 }}>
                <Rating
                  value={r.rating}
                  readOnly
                  size="small"
                  sx={{ "& .MuiRating-iconFilled": { color: GOLD } }}
                />
                {r.title && (
                  <Typography sx={{ fontWeight: 700, fontSize: 14 }}>
                    {r.title}
                  </Typography>
                )}
              </Stack>
              <Stack direction="row" alignItems="center" spacing={1} sx={{ mb: 0.8 }}>
                <Typography sx={{ fontSize: 12, color: "#7C807B" }}>
                  {r.authorName} · {formatDate(r.createdAt)}
                </Typography>
                {r.verifiedPurchase && (
                  <Stack direction="row" alignItems="center" spacing={0.3} sx={{ color: "#2E7D32" }}>
                    <VerifiedOutlined sx={{ fontSize: 14 }} />
                    <Typography sx={{ fontSize: 12, fontWeight: 700 }}>
                      Verified purchase
                    </Typography>
                  </Stack>
                )}
              </Stack>
              {r.comment && (
                <Typography sx={{ fontSize: 13.5, lineHeight: 1.7, color: "#344B4B" }}>
                  {r.comment}
                </Typography>
              )}
            </Box>
          ))}
        </Box>
      </Stack>
    </Box>
  );
};

export default ProductReviews;
