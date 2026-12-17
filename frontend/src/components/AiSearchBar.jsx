import { useEffect, useRef, useState } from "react";
import {
  Box,
  Button,
  CircularProgress,
  IconButton,
  InputBase,
  Paper,
  Stack,
  Typography,
} from "@mui/material";
import { AutoAwesomeOutlined, PhotoCameraOutlined } from "@mui/icons-material";
import { useNavigate } from "react-router-dom";

import { getSuggestions } from "../api/productApi";
import { aiPhotoSearch, aiSearch } from "../api/supportApi";

const money = (v) => `Rs. ${Number(v || 0).toLocaleString("en-IN")}`;

/** "Ask AI" search: type a sentence or upload a photo and get matching products. */
const AiSearchBar = () => {
  const navigate = useNavigate();
  const fileRef = useRef(null);
  const [query, setQuery] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [result, setResult] = useState(null);

  const token = localStorage.getItem("token");
  const [suggestions, setSuggestions] = useState([]);

  // Autocomplete: product names matching what is typed (debounced).
  useEffect(() => {
    const text = query.trim();
    if (text.length < 2) return undefined;
    let cancelled = false;
    const timer = setTimeout(() => {
      getSuggestions(text)
        .then((res) => !cancelled && setSuggestions(res.data))
        .catch(() => !cancelled && setSuggestions([]));
    }, 250);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [query]);

  const run = async (request) => {
    setLoading(true);
    setError("");
    setResult(null);
    try {
      const res = await request();
      setResult(res.data);
    } catch (e) {
      setError(
        e.response?.data?.message || "AI search is not available right now.",
      );
    } finally {
      setLoading(false);
    }
  };

  const searchText = () => {
    if (query.trim()) run(() => aiSearch(query.trim(), token));
  };

  const searchPhoto = (event) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (file) run(() => aiPhotoSearch(file, token));
  };

  const products = result?.products || [];

  return (
    <Box sx={{ mb: 3 }}>
      <Paper
        elevation={0}
        sx={{
          display: "flex",
          alignItems: "center",
          gap: 1,
          px: 2,
          py: 0.5,
          border: "1px solid #D9DDD3",
          borderRadius: 3,
        }}
      >
        <AutoAwesomeOutlined sx={{ color: "#6B4EFF" }} />
        <InputBase
          fullWidth
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && searchText()}
          placeholder='Ask AI: "red handbag under 2000" or "2000 se kam ke shoes"'
          inputProps={{ list: "ai-search-suggestions" }}
        />
        <datalist id="ai-search-suggestions">
          {suggestions.map((name) => (
            <option key={name} value={name} />
          ))}
        </datalist>
        <input
          ref={fileRef}
          type="file"
          accept="image/jpeg,image/png,image/webp"
          hidden
          onChange={searchPhoto}
        />
        <IconButton title="Search by photo" onClick={() => fileRef.current?.click()}>
          <PhotoCameraOutlined />
        </IconButton>
        <Button variant="contained" onClick={searchText} disabled={loading || !query.trim()}>
          Search
        </Button>
      </Paper>

      {loading && (
        <Stack direction="row" spacing={1} alignItems="center" sx={{ mt: 2 }}>
          <CircularProgress size={18} />
          <Typography sx={{ fontSize: 13 }}>AI is looking...</Typography>
        </Stack>
      )}

      {error && (
        <Typography sx={{ color: "error.main", fontSize: 13, mt: 2 }}>{error}</Typography>
      )}

      {result && !loading && (
        <Box sx={{ mt: 2 }}>
          {result.description && (
            <Typography sx={{ fontSize: 13, color: "#6F766F", mb: 1 }}>
              I see: {result.description}
            </Typography>
          )}
          {products.length === 0 ? (
            <Typography sx={{ fontSize: 13 }}>No matching products in stock.</Typography>
          ) : (
            <Stack direction="row" spacing={1.5} sx={{ overflowX: "auto", pb: 1 }}>
              {products.map((p) => (
                <Paper
                  key={p.id}
                  elevation={0}
                  onClick={() => navigate(`/products/${p.id}`)}
                  sx={{
                    minWidth: 190,
                    p: 1.5,
                    border: "1px solid #E5E7E0",
                    borderRadius: 2,
                    cursor: "pointer",
                  }}
                >
                  <Typography sx={{ fontWeight: 700, fontSize: 13.5 }}>{p.name}</Typography>
                  <Typography sx={{ fontSize: 12, color: "#7C807B" }}>{p.categoryName}</Typography>
                  <Typography sx={{ fontWeight: 800, mt: 0.5 }}>{money(p.price)}</Typography>
                </Paper>
              ))}
            </Stack>
          )}
        </Box>
      )}
    </Box>
  );
};

export default AiSearchBar;
