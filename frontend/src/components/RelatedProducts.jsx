import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Box, Button, Stack, Typography } from "@mui/material";
import ChevronRight from "@mui/icons-material/ChevronRight";

import { getProducts } from "../api/productApi";
import { getImageUrl, handleImageError } from "../utils/imageUrl";

const LIMIT = 5;

const formatPrice = (value) =>
  value == null ? "" : `₹${Number(value).toLocaleString("en-IN")}`;

const toList = (data) =>
  Array.isArray(data)
    ? data
    : Array.isArray(data?.content)
      ? data.content
      : Array.isArray(data?.products)
        ? data.products
        : [];

const firstImage = (product) => {
  const image = Array.isArray(product?.images) ? product.images[0] : null;
  return typeof image === "string"
    ? image
    : image?.imageUrl || image?.url || product?.imageUrl || "";
};

// "You may also like": other products from the same category, topped up with
// products from the rest of the catalogue when the category is small.
const RelatedProducts = ({ productId, categoryName }) => {
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [loaded, setLoaded] = useState(false);

  useEffect(() => {
    let cancelled = false;

    const load = async () => {
      try {
        const sameCategory = categoryName
          ? toList((await getProducts({ category: categoryName })).data)
          : [];
        let picks = sameCategory.filter((p) => p.id !== productId);

        if (picks.length < LIMIT) {
          const all = toList((await getProducts()).data);
          const have = new Set(picks.map((p) => p.id));
          const extra = all.filter((p) => p.id !== productId && !have.has(p.id));
          picks = [...picks, ...extra];
        }

        if (!cancelled) setItems(picks.slice(0, LIMIT));
      } catch {
        if (!cancelled) setItems([]);
      } finally {
        if (!cancelled) setLoaded(true);
      }
    };

    load();
    return () => {
      cancelled = true;
    };
  }, [productId, categoryName]);

  if (loaded && items.length === 0) return null;

  return (
    <Box
      component="section"
      aria-label="You may also like"
      sx={{
        backgroundColor: "#F7F1E5",
        border: "1px solid #E8DFD0",
        borderRadius: 2,
        p: { xs: 2, md: 2.5 },
        mb: 3,
      }}
    >
      <Stack
        direction="row"
        sx={{ alignItems: "center", justifyContent: "space-between", mb: 2 }}
      >
        <Typography sx={{ fontSize: 18, fontWeight: 800, color: "#233636" }}>
          You May Also Like
        </Typography>

        <Button
          endIcon={<ChevronRight />}
          onClick={() =>
            navigate(
              categoryName
                ? `/products?category=${encodeURIComponent(categoryName)}`
                : "/products",
            )
          }
          sx={{
            color: "#233636",
            fontSize: 12,
            fontWeight: 700,
            textTransform: "none",
          }}
        >
          View All
        </Button>
      </Stack>

      <Box
        sx={{
          display: "grid",
          gridTemplateColumns: {
            xs: "repeat(2,minmax(0,1fr))",
            sm: "repeat(3,minmax(0,1fr))",
            md: "repeat(5,minmax(0,1fr))",
          },
          gap: 1.5,
        }}
      >
        {!loaded && (
          <Typography
            sx={{
              gridColumn: "1 / -1",
              textAlign: "center",
              color: "#8A8378",
              fontSize: 12,
              py: 2,
            }}
          >
            Loading suggestions...
          </Typography>
        )}

        {items.map((item) => (
          <Box
            key={item.id}
            component="button"
            type="button"
            onClick={() => {
              navigate(`/products/${item.id}`);
              window.scrollTo({ top: 0, behavior: "smooth" });
            }}
            sx={{
              textAlign: "left",
              cursor: "pointer",
              backgroundColor: "#FFFFFF",
              border: "1px solid #EFE7D8",
              borderRadius: 1.5,
              p: 1,
              font: "inherit",
              "&:hover": { borderColor: "#243D3D" },
            }}
          >
            <Box
              sx={{
                height: 140,
                borderRadius: 1,
                backgroundColor: "#F3EFE7",
                overflow: "hidden",
                mb: 1,
              }}
            >
              <Box
                component="img"
                src={getImageUrl(firstImage(item))}
                onError={handleImageError}
                alt={item.name}
                loading="lazy"
                sx={{ width: "100%", height: "100%", objectFit: "contain" }}
              />
            </Box>

            <Typography
              sx={{
                fontSize: 13,
                fontWeight: 700,
                color: "#273A3A",
                display: "-webkit-box",
                WebkitLineClamp: 2,
                WebkitBoxOrient: "vertical",
                overflow: "hidden",
                minHeight: 36,
              }}
            >
              {item.name}
            </Typography>

            <Typography sx={{ fontSize: 14, fontWeight: 800, color: "#233636" }}>
              {formatPrice(item.price)}
            </Typography>
          </Box>
        ))}
      </Box>
    </Box>
  );
};

export default RelatedProducts;
