import { useEffect, useState } from "react";
import { Box, Stack, Typography } from "@mui/material";
import { AutoAwesomeOutlined } from "@mui/icons-material";

import { aiReviewSummary } from "../api/supportApi";

/** Short AI-written digest of all reviews, shown above the review list. */
const AiReviewSummary = ({ productId, reviewCount }) => {
  const [summary, setSummary] = useState(null);

  useEffect(() => {
    if (!reviewCount) return undefined;
    let cancelled = false;
    aiReviewSummary(productId, localStorage.getItem("token"))
      .then((res) => !cancelled && setSummary(res.data))
      .catch(() => !cancelled && setSummary(null));
    return () => {
      cancelled = true;
    };
  }, [productId, reviewCount]);

  if (!reviewCount || !summary) return null;

  return (
    <Box sx={{ bgcolor: "#F4F1FF", borderRadius: 2, p: 2, mb: 3 }}>
      <Stack direction="row" spacing={0.8} alignItems="center" sx={{ mb: 0.5 }}>
        <AutoAwesomeOutlined sx={{ fontSize: 16, color: "#6B4EFF" }} />
        <Typography sx={{ fontWeight: 800, fontSize: 13 }}>
          AI summary of {summary.reviewCount} reviews
        </Typography>
      </Stack>
      <Typography sx={{ fontSize: 13.5, mb: 1 }}>{summary.summary}</Typography>
      {summary.pros?.length > 0 && (
        <Typography sx={{ fontSize: 12.5, color: "#2E7D32" }}>
          👍 {summary.pros.join(" · ")}
        </Typography>
      )}
      {summary.cons?.length > 0 && (
        <Typography sx={{ fontSize: 12.5, color: "#B3261E" }}>
          👎 {summary.cons.join(" · ")}
        </Typography>
      )}
    </Box>
  );
};

export default AiReviewSummary;
