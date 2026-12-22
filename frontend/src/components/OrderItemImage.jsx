import { Box } from "@mui/material";
import { getImageUrl } from "../utils/imageUrl";

const FALLBACK = "/placeholder-product.svg";

// `images` is the productId -> current image map from useProductImages.
export default function OrderItemImage({ item, images = {}, padding = 0.5 }) {
  const source = images[item.productId] || item.productImage;

  const handleError = (event) => {
    const img = event.currentTarget;
    // Guard: if the fallback itself fails, stop instead of looping.
    if (img.dataset.fallbackApplied) return;
    img.dataset.fallbackApplied = "true";
    img.src = FALLBACK;
  };

  return (
    <Box
      component="img"
      key={source}
      src={source ? getImageUrl(source) : FALLBACK}
      alt={item.productName}
      onError={handleError}
      sx={{
        width: "100%",
        height: "100%",
        objectFit: "contain",
        p: padding,
      }}
    />
  );
}
