import {
  Box,
  Button,
  IconButton,
  Typography,
  Divider,
  Rating,
  Stack,
  Breadcrumbs,
} from "@mui/material";

import { getImageUrl, handleImageError } from "../utils/imageUrl";
import {
  FavoriteBorder,
  Favorite,
  ShoppingCartOutlined,
  Remove,
  Add,
  ChevronLeft,
  ChevronRight,
  LocalShippingOutlined,
  AutorenewOutlined,
  VerifiedOutlined,
  CreditCardOutlined,
  LocalOfferOutlined,
  FullscreenOutlined,
} from "@mui/icons-material";

import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

import { getProductById } from "../api/productApi";
import { addToCart } from "../api/cartApi";
import { useAuth } from "../context/AuthContext";
import { useCart } from "../context/CartContext";
import { useWishlist } from "../context/WishlistContext";
import { addToWishlist, removeFromWishlist } from "../api/wishlistApi";
import RecentlyViewed from "../components/RecentlyViewed";
import ImageLightbox from "../components/ImageLightbox";
import ProductReviews from "../components/ProductReviews";
import { trackProductView } from "../utils/recentlyViewed";


const ProductDetailsPage = () => {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { wishlist, fetchWishlist } = useWishlist();
  const { productId } = useParams();

  const { fetchCart } = useCart();

  const [product, setProduct] = useState(null);
  const [selectedImageIndex, setSelectedImageIndex] = useState(0);
  const [hoverZoom, setHoverZoom] = useState({ active: false, x: 50, y: 50 });
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [quantity, setQuantity] = useState(1);
  const [loading, setLoading] = useState(true);
  const [ratingInfo, setRatingInfo] = useState(null);
  const [activeTab, setActiveTab] = useState("description");

  const wishlistItem = wishlist?.items?.find(
    (item) => item.productId === product?.id,
  );

  const isWishlisted = Boolean(wishlistItem);

  const [wishlistUpdating, setWishlistUpdating] = useState(false);

  // --------------------------------------------------
  // Fetch product
  // --------------------------------------------------

  useEffect(() => {
    const fetchProduct = async () => {
      try {
        setLoading(true);

        const response = await getProductById(productId);

        setProduct(response.data);
        setSelectedImageIndex(0);
        trackProductView(response.data);
      } catch (error) {
        console.error("Failed to fetch product:", error);
        setProduct(null);
      } finally {
        setLoading(false);
      }
    };

    fetchProduct();
  }, [productId]);

  // --------------------------------------------------
  // Sort images by display order
  // --------------------------------------------------

  const images = useMemo(() => {
    if (!product?.images?.length) {
      return [];
    }

    return [...product.images].sort(
      (a, b) => (a.displayOrder ?? 0) - (b.displayOrder ?? 0),
    );
  }, [product]);

  const selectedImage = images[selectedImageIndex];

  const imageUrl = selectedImage ? getImageUrl(selectedImage.imageUrl) : null;

  const lightboxImages = images.map((image, index) => ({
    url: getImageUrl(image.imageUrl),
    alt: `${product?.name || "Product"} ${index + 1}`,
  }));

  // Magnifier: follow the mouse over the main picture (mouse devices only)
  const handleZoomMove = (event) => {
    if (!imageUrl || !window.matchMedia("(hover: hover)").matches) return;
    const rect = event.currentTarget.getBoundingClientRect();
    setHoverZoom({
      active: true,
      x: ((event.clientX - rect.left) / rect.width) * 100,
      y: ((event.clientY - rect.top) / rect.height) * 100,
    });
  };

  // --------------------------------------------------
  // Discount
  // --------------------------------------------------

  const discountPercentage =
    product?.mrp && product?.price
      ? Math.round(((product.mrp - product.price) / product.mrp) * 100)
      : 0;

  // --------------------------------------------------
  // Category name
  // --------------------------------------------------

  const categoryName = product?.categoryName;
  const parentCategoryName = product?.parentCategoryName;

  // --------------------------------------------------
  // Quantity
  // --------------------------------------------------

  const decreaseQuantity = () => {
    setQuantity((previous) => Math.max(1, previous - 1));
  };

  const increaseQuantity = () => {
    setQuantity((previous) => Math.min(product?.stock || 1, previous + 1));
  };

  // --------------------------------------------------
  // Image navigation
  // --------------------------------------------------

  const previousImage = () => {
    if (images.length === 0) return;

    setSelectedImageIndex((previous) =>
      previous === 0 ? images.length - 1 : previous - 1,
    );
  };

  const nextImage = () => {
    if (images.length === 0) return;

    setSelectedImageIndex((previous) =>
      previous === images.length - 1 ? 0 : previous + 1,
    );
  };

  const handleAddToCart = async () => {
    try {
      const token = localStorage.getItem("token");

      const response = await addToCart(
        {
          productId: product.id,
          quantity,
        },
        token,
        user.id,
      );

      console.log("Add to Cart response:", product.id, quantity);
      console.log("Response data:", response);
      // alert("Product added to cart successfully");

      await fetchCart();
    } catch (error) {
      console.error("Failed to add product to cart:", error);

      console.error("Backend response:", error.response?.data);
      // alert(error.response?.data?.message || "Failed to add product to cart");
    }
  };

  const handleWishlistToggle = async () => {
    if (!user?.id) {
      navigate("/login");
      return;
    }

    try {
      setWishlistUpdating(true);

      const token = localStorage.getItem("token");

      if (isWishlisted) {
        await removeFromWishlist(wishlistItem.id, token, user.id);

        console.log("Removed from wishlist:", product.id);
      } else {
        const response = await addToWishlist(product.id, token, user.id);

        console.log("Added to wishlist:", response.data);
      }

      await fetchWishlist();
    } catch (error) {
      console.error("Failed to update wishlist:", error);

      console.error("Backend response:", error.response?.data);
    } finally {
      setWishlistUpdating(false);
    }
  };

  // --------------------------------------------------
  // Loading
  // --------------------------------------------------

  if (loading) {
    return (
      <Box className="flex min-h-[70vh] items-center justify-center">
        <Typography
          sx={{
            color: "#8A8378",
            fontSize: 14,
          }}
        >
          Loading product...
        </Typography>
      </Box>
    );
  }

  // --------------------------------------------------
  // Product not found
  // --------------------------------------------------

  if (!product) {
    return (
      <Box className="flex min-h-[70vh] flex-col items-center justify-center gap-4">
        <Typography
          sx={{
            color: "#2D3A3A",
            fontSize: 18,
            fontWeight: 700,
          }}
        >
          Product not found
        </Typography>

        <Button
          onClick={() => navigate(-1)}
          sx={{
            backgroundColor: "#E9B44C",
            color: "#2D3A3A",
            textTransform: "none",
            fontWeight: 700,
            px: 3,
            "&:hover": {
              backgroundColor: "#E9B44C",
            },
          }}
        >
          Go Back
        </Button>
      </Box>
    );
  }

  return (
    <Box
      sx={{
        backgroundColor: "#FFFCF4",
        minHeight: "100%",
        px: {
          xs: 2,
          md: 3,
          lg: 4,
        },
        py: 3,
      }}
    >
      <Box
        sx={{
          maxWidth: 1250,
          mx: "auto",
        }}
      >
        {/* =========================================================
            BREADCRUMB
        ========================================================= */}

        <Breadcrumbs
          separator="›"
          sx={{
            mb: 3,
            "& .MuiBreadcrumbs-separator": {
              color: "#8A8378",
            },
          }}
        >
          <Typography
            onClick={() => navigate("/dashboard")}
            sx={{
              color: "#2D3A3A",
              fontSize: 13,
              cursor: "pointer",
              "&:hover": {
                textDecoration: "underline",
              },
            }}
          >
            Home
          </Typography>

          {parentCategoryName && (
            <Typography
              sx={{
                color: "#8A8378",
                fontSize: 13,
              }}
            >
              {parentCategoryName}
            </Typography>
          )}

          {categoryName && (
            <Typography
              sx={{
                color: "#8A8378",
                fontSize: 13,
              }}
            >
              {categoryName}
            </Typography>
          )}

          <Typography
            sx={{
              color: "#2D3A3A",
              fontSize: 13,
              fontWeight: 700,
            }}
          >
            {product.name}
          </Typography>
        </Breadcrumbs>

        {/* =========================================================
            MAIN PRODUCT SECTION
        ========================================================= */}

        <Box
          sx={{
            display: "grid",
            gridTemplateColumns: {
              xs: "1fr",
              lg: "minmax(0, 1.55fr) minmax(380px, 1fr)",
            },
            gap: {
              xs: 4,
              lg: 3,
            },
            alignItems: "start",
          }}
        >
          {/* =======================================================
              LEFT - PRODUCT IMAGES
          ======================================================= */}

          <Box>
            <Box
              sx={{
                display: "grid",
                gridTemplateColumns: {
                  xs: "70px minmax(0,1fr)",
                  sm: "82px minmax(0,1fr)",
                },
                gap: 1.5,
              }}
            >
              {/* -----------------------------
                  THUMBNAILS
              ----------------------------- */}

              <Box
                sx={{
                  display: "flex",
                  flexDirection: "column",
                  gap: 1.2,
                }}
              >
                {images.map((image, index) => {
                  const thumbnailUrl = getImageUrl(image.imageUrl);

                  return (
                    <Box
                      key={image.id}
                      onClick={() => setSelectedImageIndex(index)}
                      sx={{
                        width: {
                          xs: 68,
                          sm: 78,
                        },
                        height: {
                          xs: 68,
                          sm: 78,
                        },
                        borderRadius: 1.5,
                        overflow: "hidden",
                        cursor: "pointer",
                        backgroundColor: "#F3EFE7",
                        border:
                          selectedImageIndex === index
                            ? "2px solid #E9B44C"
                            : "1px solid #DDD6CA",
                        transition: "all .2s ease",
                        "&:hover": {
                          borderColor: "#E9B44C",
                        },
                      }}
                    >
                      <Box
                        component="img"
                        src={thumbnailUrl}
                        onError={handleImageError}
                        alt={`${product.name} ${index + 1}`}
                        sx={{
                          width: "100%",
                          height: "100%",
                          objectFit: "contain",
                          p: 0.5,
                        }}
                      />
                    </Box>
                  );
                })}
              </Box>

              {/* -----------------------------
                  MAIN IMAGE
              ----------------------------- */}

              <Box
                onMouseMove={handleZoomMove}
                onMouseLeave={() => setHoverZoom((zoom) => ({ ...zoom, active: false }))}
                onClick={() => imageUrl && setLightboxOpen(true)}
                sx={{
                  position: "relative",
                  height: {
                    xs: 380,
                    sm: 450,
                    md: 500,
                  },
                  borderRadius: 2,
                  overflow: "hidden",
                  backgroundColor: "#F3EFE7",
                  border: "1px solid #E8E1D5",
                  cursor: imageUrl ? "zoom-in" : "default",
                }}
              >
                {imageUrl ? (
                  <Box
                    component="img"
                    src={imageUrl}
                    onError={handleImageError}
                    alt={product.name}
                    draggable={false}
                    sx={{
                      width: "100%",
                      height: "100%",
                      objectFit: "contain",
                      p: {
                        xs: 2,
                        sm: 3,
                        md: 4,
                      },
                      transform: hoverZoom.active ? "scale(2.4)" : "scale(1)",
                      transformOrigin: `${hoverZoom.x}% ${hoverZoom.y}%`,
                      transition: hoverZoom.active
                        ? "transform .12s ease-out"
                        : "transform .25s ease",
                      userSelect: "none",
                    }}
                  />
                ) : (
                  <Box className="flex h-full items-center justify-center">
                    <Typography
                      sx={{
                        color: "#8A8378",
                        fontSize: 14,
                      }}
                    >
                      No image available
                    </Typography>
                  </Box>
                )}

                {/* Discount badge */}

                {discountPercentage > 0 && (
                  <Box
                    sx={{
                      position: "absolute",
                      top: 14,
                      left: 14,
                      backgroundColor: "#F20D5A",
                      color: "#FFFFFF",
                      px: 1.5,
                      py: 0.8,
                      borderRadius: 1,
                      fontSize: 12,
                      fontWeight: 800,
                    }}
                  >
                    {discountPercentage}% OFF
                  </Box>
                )}

                {/* Previous */}

                {images.length > 1 && (
                  <IconButton
                    onClick={(event) => {
                      event.stopPropagation();
                      previousImage();
                    }}
                    sx={{
                      position: "absolute",
                      left: 12,
                      top: "50%",
                      transform: "translateY(-50%)",
                      width: 38,
                      height: 38,
                      backgroundColor: "rgba(255,255,255,.95)",
                      border: "1px solid #E1DACD",
                      boxShadow: "0 3px 10px rgba(0,0,0,.08)",
                      "&:hover": {
                        backgroundColor: "#FFFFFF",
                      },
                    }}
                  >
                    <ChevronLeft />
                  </IconButton>
                )}

                {/* Next */}

                {images.length > 1 && (
                  <IconButton
                    onClick={(event) => {
                      event.stopPropagation();
                      nextImage();
                    }}
                    sx={{
                      position: "absolute",
                      right: 12,
                      top: "50%",
                      transform: "translateY(-50%)",
                      width: 38,
                      height: 38,
                      backgroundColor: "rgba(255,255,255,.95)",
                      border: "1px solid #E1DACD",
                      boxShadow: "0 3px 10px rgba(0,0,0,.08)",
                      "&:hover": {
                        backgroundColor: "#FFFFFF",
                      },
                    }}
                  >
                    <ChevronRight />
                  </IconButton>
                )}

                {/* Fullscreen */}

                <IconButton
                  aria-label="View larger"
                  onClick={(event) => {
                    event.stopPropagation();
                    if (imageUrl) setLightboxOpen(true);
                  }}
                  sx={{
                    position: "absolute",
                    right: 12,
                    bottom: 12,
                    width: 36,
                    height: 36,
                    backgroundColor: "rgba(255,255,255,.95)",
                    border: "1px solid #E1DACD",
                    "&:hover": {
                      backgroundColor: "#FFFFFF",
                    },
                  }}
                >
                  <FullscreenOutlined sx={{ fontSize: 19 }} />
                </IconButton>
              </Box>
            </Box>
          </Box>

          <ImageLightbox
            open={lightboxOpen}
            images={lightboxImages}
            index={selectedImageIndex}
            onIndexChange={setSelectedImageIndex}
            onClose={() => setLightboxOpen(false)}
            onError={handleImageError}
          />

          {/* =======================================================
              RIGHT - PRODUCT INFORMATION
          ======================================================= */}

          <Box>
            {/* Brand */}

            <Typography
              sx={{
                color: "#6F766F",
                fontSize: 12,
                fontWeight: 600,
                mb: 0.8,
              }}
            >
              {categoryName || "Marketplace"}
            </Typography>

            {/* Product Name */}

            <Typography
              sx={{
                color: "#162A32",
                fontSize: {
                  xs: 28,
                  md: 32,
                },
                lineHeight: 1.15,
                fontWeight: 800,
                mb: 1.2,
              }}
            >
              {product.name}
            </Typography>

            {/* Rating */}

            <Stack
              direction="row"
              alignItems="center"
              spacing={0.8}
              sx={{ mb: 2.2 }}
            >
              <Rating
                value={ratingInfo?.average ?? (product.rating || 0)}
                precision={0.1}
                readOnly
                size="small"
                sx={{
                  "& .MuiRating-iconFilled": {
                    color: "#E9A719",
                  },
                }}
              />

              <Typography
                sx={{
                  color: "#344B4B",
                  fontSize: 12,
                  fontWeight: 700,
                }}
              >
                {(ratingInfo?.average ?? (product.rating || 0)).toFixed(1)}
              </Typography>

              <Typography
                sx={{
                  color: "#7C807B",
                  fontSize: 12,
                }}
              >
                ({ratingInfo?.count ?? (product.reviews || 0)} reviews)
              </Typography>
            </Stack>

            {/* Short description */}

            <Typography
              sx={{
                color: "#6F766F",
                fontSize: 13,
                lineHeight: 1.7,
                mb: 2.5,
              }}
            >
              {product.description}
            </Typography>

            {/* Price */}

            <Stack
              direction="row"
              alignItems="center"
              spacing={1.2}
              sx={{
                mb: 0.8,
                flexWrap: "wrap",
              }}
            >
              <Typography
                sx={{
                  color: "#1D3737",
                  fontSize: 28,
                  fontWeight: 800,
                }}
              >
                ₹{Number(product.price).toLocaleString("en-IN")}
              </Typography>

              <Typography
                sx={{
                  color: "#8A8378",
                  fontSize: 25,
                  textDecoration: "line-through",
                }}
              >
                ₹{Number(product.mrp).toLocaleString("en-IN")}
              </Typography>

              {discountPercentage > 0 && (
                <Typography
                  sx={{
                    backgroundColor: "#DDF1E2",
                    color: "#258144",
                    borderRadius: 1,
                    alignItems: "center",
                    display: "flex",
                    px: 1,
                    py: 0.5,
                    fontSize: 15,
                    fontWeight: 800,
                  }}
                >
                  {discountPercentage}% OFF
                </Typography>
              )}
            </Stack>

            <Typography
              sx={{
                color: "#777B75",
                fontSize: 11,
                mb: 2,
              }}
            >
              Inclusive of all taxes
            </Typography>

            {/* Savings */}

            {discountPercentage > 0 && (
              <Box
                sx={{
                  display: "flex",
                  alignItems: "center",
                  gap: 1,
                  backgroundColor: "#EAF6EC",
                  borderRadius: 1,
                  px: 1.5,
                  py: 1,
                  mb: 2.5,
                }}
              >
                <LocalOfferOutlined
                  sx={{
                    fontSize: 18,
                    color: "#218344",
                  }}
                />

                <Typography
                  sx={{
                    color: "#218344",
                    fontSize: 12,
                    fontWeight: 700,
                  }}
                >
                  Save ₹
                  {Number(product.mrp - product.price).toLocaleString("en-IN")}{" "}
                  on this item!
                </Typography>
              </Box>
            )}

            <Divider sx={{ mb: 2.5 }} />

            {/* Stock */}

            <Box sx={{ mb: 2.5 }}>
              <Typography
                sx={{
                  color: "#273A3A",
                  fontSize: 13,
                  fontWeight: 700,
                  mb: 0.8,
                }}
              >
                Availability
              </Typography>

              <Stack direction="row" alignItems="center" spacing={0.8}>
                <Box
                  sx={{
                    width: 8,
                    height: 8,
                    borderRadius: "50%",
                    backgroundColor: product.stock > 0 ? "#1DA45B" : "#C62828",
                  }}
                />

                <Typography
                  sx={{
                    color: product.stock > 0 ? "#218344" : "#C62828",
                    fontSize: 12,
                    fontWeight: 700,
                  }}
                >
                  {product.stock > 0
                    ? `${product.stock} items available`
                    : "Out of stock"}
                </Typography>
              </Stack>
            </Box>

            {/* Quantity */}

            <Typography
              sx={{
                color: "#273A3A",
                fontSize: 13,
                fontWeight: 700,
                mb: 1,
              }}
            >
              Quantity
            </Typography>

            <Stack
              direction="row"
              alignItems="center"
              spacing={1}
              sx={{ mb: 2.5 }}
            >
              <IconButton
                onClick={decreaseQuantity}
                disabled={quantity <= 1}
                sx={{
                  width: 36,
                  height: 36,
                  border: "1px solid #DDD6CA",
                  borderRadius: 1.5,
                  color: "#2D3A3A",
                }}
              >
                <Remove sx={{ fontSize: 18 }} />
              </IconButton>

              <Typography
                sx={{
                  minWidth: 32,
                  textAlign: "center",
                  fontSize: 14,
                  fontWeight: 700,
                  display: "flex",
                  justifyContent: "center",
                  alignItems: "center",
                }}
              >
                {quantity}
              </Typography>

              <IconButton
                onClick={increaseQuantity}
                disabled={quantity >= product.stock}
                sx={{
                  width: 36,
                  height: 36,
                  border: "1px solid #DDD6CA",
                  borderRadius: 1.5,
                  color: "#2D3A3A",
                }}
              >
                <Add sx={{ fontSize: 18 }} />
              </IconButton>
            </Stack>

            {/* Actions */}

            <Stack
              direction={{
                xs: "column",
                sm: "row",
              }}
              spacing={1.2}
              sx={{ mb: 3 }}
            >
              <Button
                fullWidth
                startIcon={<ShoppingCartOutlined />}
                disabled={product.stock <= 0}
                type="button"
                onClick={handleAddToCart}
                sx={{
                  py: 1.35,
                  backgroundColor: "#E9B44C",
                  color: "#172C30",
                  fontSize: 13,
                  fontWeight: 800,
                  textTransform: "none",
                  borderRadius: 1,
                  boxShadow: "none",
                  "&:hover": {
                    backgroundColor: "#DFA83D",
                    boxShadow: "none",
                  },
                }}
              >
                Add to Cart
              </Button>

              <Button
                fullWidth
                disabled={wishlistUpdating}
                onClick={(event) => {
                  event.stopPropagation();
                  handleWishlistToggle();
                }}
                startIcon={isWishlisted ? <Favorite /> : <FavoriteBorder />}
                sx={{
                  py: 1.35,
                  backgroundColor: isWishlisted ? "#FFF1F2" : "#FFFFFF",
                  color: isWishlisted ? "#C84B55" : "#263A3A",
                  border: "1px solid #DDD6CA",
                  fontSize: 13,
                  fontWeight: 800,
                  textTransform: "none",
                  borderRadius: 1,
                  "&:hover": {
                    backgroundColor: isWishlisted ? "#FFE7EA" : "#FFF8F5",
                  },
                }}
              >
                {wishlistUpdating
                  ? "Updating..."
                  : isWishlisted
                    ? "Remove from Wishlist"
                    : "Add to Wishlist"}
              </Button>
            </Stack>

            {/* Benefits */}

            <Box
              sx={{
                display: "grid",
                gridTemplateColumns: "repeat(2, minmax(0,1fr))",
                gap: 1.5,
                pt: 1,
              }}
            >
              <Benefit
                icon={<LocalShippingOutlined />}
                title="Free Delivery"
                subtitle="On orders above ₹499"
              />

              <Benefit
                icon={<AutorenewOutlined />}
                title="7 Days Return"
                subtitle="Easy returns"
              />

              <Benefit
                icon={<VerifiedOutlined />}
                title="1 Year Warranty"
                subtitle="Brand warranty"
              />

              <Benefit
                icon={<CreditCardOutlined />}
                title="Secure Payment"
                subtitle="100% secure"
              />
            </Box>
          </Box>
        </Box>

        {/* =========================================================
            PRODUCT INFORMATION TABS
        ========================================================= */}

        <Box
          sx={{
            mt: 5,
            borderTop: "1px solid #E5DED1",
            borderBottom: "1px solid #E5DED1",
          }}
        >
          <Stack
            direction="row"
            spacing={{
              xs: 2.5,
              md: 5,
            }}
            sx={{
              overflowX: "auto",
              py: 1.5,
            }}
          >
            {[
              { key: "description", label: "Description" },
              { key: "specifications", label: "Specifications" },
              {
                key: "reviews",
                label: `Reviews (${ratingInfo?.count ?? (product.reviews || 0)})`,
              },
              { key: "questions", label: "Questions" },
              { key: "shipping", label: "Shipping & Returns" },
            ].map((tab) => {
              const selected = activeTab === tab.key;
              return (
                <Typography
                  key={tab.key}
                  component="button"
                  type="button"
                  onClick={() => setActiveTab(tab.key)}
                  sx={{
                    flexShrink: 0,
                    fontSize: 13,
                    fontFamily: "inherit",
                    fontWeight: selected ? 800 : 600,
                    color: selected ? "#183B3B" : "#5E655F",
                    background: "none",
                    border: 0,
                    cursor: "pointer",
                    p: 0,
                    pb: 0.8,
                    borderBottom: selected
                      ? "2px solid #183B3B"
                      : "2px solid transparent",
                    "&:hover": { color: "#183B3B" },
                  }}
                >
                  {tab.label}
                </Typography>
              );
            })}
          </Stack>
        </Box>

        {/* =========================================================
            DESCRIPTION
        ========================================================= */}

        {activeTab === "description" && (
        <Box
          sx={{
            display: "grid",
            gridTemplateColumns: {
              xs: "1fr",
              md: "1.7fr 1fr",
            },
            gap: 4,
            py: 4,
          }}
        >
          <Box>
            <Typography
              sx={{
                fontSize: 19,
                fontWeight: 800,
                color: "#233636",
                mb: 1.5,
              }}
            >
              Product Description
            </Typography>

            <Typography
              sx={{
                fontSize: 13,
                lineHeight: 1.8,
                color: "#68706B",
                whiteSpace: "pre-line",
              }}
            >
              {product.description}
            </Typography>
          </Box>

          {/* Secondary product image */}

          {images.length > 1 && (
            <Box
              sx={{
                height: 230,
                borderRadius: 1.5,
                overflow: "hidden",
                backgroundColor: "#F3EFE7",
              }}
            >
              <Box
                component="img"
                src={getImageUrl(images[1].imageUrl)}
                onError={handleImageError}
                alt={`${product.name} detail`}
                sx={{
                  width: "100%",
                  height: "100%",
                  objectFit: "contain",
                  p: 2,
                }}
              />
            </Box>
          )}
        </Box>

        )}

        {activeTab === "specifications" && (
          <Box sx={{ py: 4, maxWidth: 640 }}>
            <Typography sx={{ fontSize: 19, fontWeight: 800, color: "#233636", mb: 2 }}>
              Specifications
            </Typography>
            {[
              ["Product name", product.name],
              ["Category", product.categoryName || product.category?.name],
              ["Price", `₹${Number(product.price || 0).toLocaleString("en-IN")}`],
              product.mrp && Number(product.mrp) > Number(product.price)
                ? ["MRP", `₹${Number(product.mrp).toLocaleString("en-IN")}`]
                : null,
              [
                "Availability",
                product.stock > 0 ? `In stock (${product.stock} left)` : "Out of stock",
              ],
              ["Product ID", `#${product.id}`],
            ]
              .filter((row) => row && row[1])
              .map(([label, value]) => (
                <Box
                  key={label}
                  sx={{
                    display: "flex",
                    py: 1.2,
                    borderBottom: "1px solid #EEE8DC",
                    fontSize: 13.5,
                  }}
                >
                  <Box sx={{ width: 180, color: "#7C807B", fontWeight: 600 }}>{label}</Box>
                  <Box sx={{ color: "#233636" }}>{value}</Box>
                </Box>
              ))}
          </Box>
        )}

        {activeTab === "questions" && (
          <Box sx={{ py: 4, maxWidth: 640 }}>
            <Typography sx={{ fontSize: 19, fontWeight: 800, color: "#233636", mb: 1.5 }}>
              Questions
            </Typography>
            <Typography sx={{ fontSize: 13.5, color: "#68706B", lineHeight: 1.8 }}>
              Have a question about this product? Ask our AI assistant using the chat
              button at the bottom right. It can check stock, price, delivery and our
              policies for you.
            </Typography>
          </Box>
        )}

        {activeTab === "shipping" && (
          <Box sx={{ py: 4, maxWidth: 640 }}>
            <Typography sx={{ fontSize: 19, fontWeight: 800, color: "#233636", mb: 1.5 }}>
              Shipping and returns
            </Typography>
            <Typography sx={{ fontSize: 13.5, color: "#68706B", lineHeight: 1.9 }}>
              • You can track every order step by step on the order page.
              <br />
              • Delivered orders can be returned within 7 days. Open the order and use
              "Return this order".
              <br />
              • Approved returns are refunded to the original payment method.
              <br />
              • You can download a PDF invoice for every paid order.
            </Typography>
          </Box>
        )}

        {/* Always mounted so the review count in the tab stays up to date. */}
        <Box sx={{ display: activeTab === "reviews" ? "block" : "none" }}>
          <ProductReviews
            key={`reviews-${productId}`}
            productId={product.id}
            onSummary={setRatingInfo}
          />
        </Box>

        {/* Products the shopper looked at before this one */}
        <RecentlyViewed key={productId} excludeId={product.id} />

        {/* =========================================================
            YOU MAY ALSO LIKE
        ========================================================= */}

        <Box
          sx={{
            backgroundColor: "#F7F1E5",
            border: "1px solid #E8DFD0",
            borderRadius: 2,
            p: {
              xs: 2,
              md: 2.5,
            },
            mb: 3,
          }}
        >
          <Stack
            direction="row"
            justifyContent="space-between"
            alignItems="center"
            sx={{ mb: 2, display: "flex", justifyContent: "space-between" }}
          >
            <Typography
              sx={{
                fontSize: 18,
                fontWeight: 800,
                color: "#233636",
              }}
            >
              You May Also Like
            </Typography>

            <Button
              endIcon={<ChevronRight />}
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
            {/* We intentionally keep this section ready for your
                GET /api/products integration. */}
            <Typography
              sx={{
                gridColumn: "1 / -1",
                textAlign: "center",
                color: "#8A8378",
                fontSize: 12,
                py: 2,
              }}
            >
              More products will appear here.
            </Typography>
          </Box>
        </Box>
      </Box>
    </Box>
  );
};

// ================================================================
// BENEFIT COMPONENT
// ================================================================

const Benefit = ({ icon, title, subtitle }) => {
  return (
    <Stack direction="row" spacing={1} alignItems="flex-start">
      <Box
        sx={{
          color: "#243D3D",
          display: "flex",
          pt: 0.2,
        }}
      >
        {icon}
      </Box>

      <Box>
        <Typography
          sx={{
            color: "#273A3A",
            fontSize: 11,
            fontWeight: 800,
          }}
        >
          {title}
        </Typography>

        <Typography
          sx={{
            color: "#858980",
            fontSize: 9.5,
            mt: 0.2,
          }}
        >
          {subtitle}
        </Typography>
      </Box>
    </Stack>
  );
};

export default ProductDetailsPage;
