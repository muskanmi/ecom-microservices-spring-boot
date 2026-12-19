const API_URL = import.meta.env.VITE_API_URL || "";

// Images that ship with the storefront itself (frontend/public/products/...).
// They are served by the web server of the UI, not by the API gateway.
export const isLocalAsset = (url) => /^\/(products|assets)\//.test(url || "");

export const getImageUrl = (imageUrl) => {
  if (!imageUrl) {
    return "/placeholder-product.svg";
  }

  // Already a complete URL
  if (/^(https?:|data:|blob:)/i.test(imageUrl)) {
    return imageUrl;
  }

  // Bundled with the frontend
  if (isLocalAsset(imageUrl)) {
    return imageUrl;
  }

  // Uploaded through the catalog service
  return `${API_URL}${imageUrl.startsWith("/") ? "" : "/"}${imageUrl}`;
};
