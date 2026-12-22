import { useEffect, useState } from "react";
import { getProducts } from "../api/productApi";

// One catalogue request shared by every order card on the page.
// Order items only keep the image URL from the day the order was placed,
// which breaks when the image is re-uploaded or moved. The catalogue always
// has the current one, so it wins and the saved URL is only a fallback.
let cache = null;

const loadProductImages = () => {
  if (!cache) {
    cache = getProducts()
      .then((response) => {
        const data = response.data;
        const list = Array.isArray(data) ? data : data?.content || [];
        const map = {};
        list.forEach((product) => {
          const url = product?.images?.[0]?.imageUrl;
          if (product?.id != null && url) map[product.id] = url;
        });
        return map;
      })
      .catch(() => {
        cache = null; // allow a retry on the next mount
        return {};
      });
  }
  return cache;
};

export default function useProductImages() {
  const [images, setImages] = useState({});

  useEffect(() => {
    let cancelled = false;
    loadProductImages().then((map) => {
      if (!cancelled) setImages(map);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  return images;
}
