export function getProductImageUrl(imageUrl) {
  if (!imageUrl) {
    return null;
  }

  if (
    imageUrl.startsWith("http://") ||
    imageUrl.startsWith("https://") ||
    imageUrl.startsWith("data:")
  ) {
    return imageUrl;
  }

  // Sample product pictures ship with this app (public/products), so they load from here.
  if (imageUrl.startsWith("/products/")) {
    return imageUrl;
  }

  return `${import.meta.env.VITE_CATALOG_URL}${imageUrl}`;
}
