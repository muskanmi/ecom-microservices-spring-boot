import {
  Alert,
  Box,
  Button,
  Divider,
  IconButton,
  Paper,
  Stack,
  Typography,
} from "@mui/material";

import { getImageUrl, handleImageError } from "../utils/imageUrl";
import AddIcon from "@mui/icons-material/Add";
import RemoveIcon from "@mui/icons-material/Remove";
import ShoppingCartOutlinedIcon from "@mui/icons-material/ShoppingCartOutlined";

import { useCart } from "../context/CartContext";
import { useNavigate } from "react-router-dom";
import { removeCartItem, updateCartItem } from "../api/cartApi";
import { useAuth } from "../context/AuthContext";
import { useState } from "react";
import { useWishlist } from "../context/WishlistContext";
import { addToWishlist, removeFromWishlist } from "../api/wishlistApi";


const CartPage = () => {
  const { cart, cartItemCount, fetchCart } = useCart();
  const { fetchWishlist } = useWishlist();

  const navigate = useNavigate();

  const { user } = useAuth();

  const [quantityErrors, setQuantityErrors] = useState({});

  const subtotal = cart.items.reduce(
    (total, item) => total + item.product.price * item.quantity,
    0,
  );

  const totalMrp = cart.items.reduce(
    (total, item) => total + item.product.mrp * item.quantity,
    0,
  );

  const savings = totalMrp - subtotal;

  const handleQuantityChange = async (item, newQuantity) => {
    if (newQuantity < 1) {
      return;
    }

    const isIncreasing = newQuantity > item.quantity;

    if (isIncreasing && newQuantity > item.product.stock) {
      setQuantityErrors((prev) => ({
        ...prev,
        [item.id]: `Only ${item.product.stock} items are available`,
      }));
      return;
    }

    setQuantityErrors((prev) => ({
      ...prev,
      [item.id]: "",
    }));

    try {
      const token = localStorage.getItem("token");

      await updateCartItem(item.id, newQuantity, token, user.id);

      await fetchCart();
    } catch (error) {
      console.error("Failed to update quantity:", error);
    }
  };

  const handleRemoveItem = async (itemId) => {
    try {
      console.log(itemId, "itemId");

      const token = localStorage.getItem("token");

      await removeCartItem(itemId, token, user.id);

      await fetchCart();
    } catch (error) {
      console.error("Failed to remove cart item:", error);
    }
  };

  const handleSaveForLater = async (item) => {
    try {
      const token = localStorage.getItem("token");

      // 1. Add the product to wishlist
      await addToWishlist(item.product.id, token, user.id);

      // 2. Remove the item from cart
      await removeCartItem(item.id, token, user.id);

      // 3. Refresh both states
      await Promise.all([fetchCart(), fetchWishlist()]);

      // Redirect to wishlist
      navigate("/wishlist");
    } catch (error) {
      console.error("Failed to save item for later:", error);

      console.error("Backend response:", error.response?.data);
    }
  };

  // disbale checkout button
  const hasStockIssue = cart.items.some(
    (item) => item.quantity > item.product.stock,
  );

  if (cartItemCount === 0) {
    return (
      <Box
        sx={{
          minHeight: "70vh",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        <Stack spacing={2} alignItems="center">
          <ShoppingCartOutlinedIcon
            sx={{
              fontSize: 72,
              color: "#8A8378",
            }}
          />

          <Typography
            sx={{
              fontSize: "1.5rem",
              fontWeight: 700,
            }}
          >
            Your cart is empty
          </Typography>

          <Button
            variant="contained"
            onClick={() => navigate("/dashboard")}
            sx={{
              bgcolor: "#123C36",
              "&:hover": {
                bgcolor: "#0B2A26",
              },
            }}
          >
            Continue Shopping
          </Button>
        </Stack>
      </Box>
    );
  }

  return (
    <Box
      sx={{
        bgcolor: "#F8F4EA",
        minHeight: "100vh",
        p: {
          xs: 2,
          md: 4,
        },
      }}
    >
      <Typography
        sx={{
          fontSize: {
            xs: "1.6rem",
            md: "2rem",
          },
          fontWeight: 700,
          color: "#183F38",
          mb: 1,
        }}
      >
        Shopping Cart
      </Typography>

      <Typography
        sx={{
          color: "#777",
          mb: 3,
        }}
      >
        {cartItemCount} item
        {cartItemCount !== 1 ? "s" : ""}
      </Typography>

      {hasStockIssue && (
        <Alert
          severity="error"
          sx={{
            mb: 3,
            borderRadius: 1.5,
            alignItems: "center",
          }}
        >
          One or more items in your cart exceed the currently available stock.
          Please reduce the quantity before proceeding to checkout.
        </Alert>
      )}

      <Box
        sx={{
          display: "grid",
          gridTemplateColumns: {
            xs: "1fr",
            lg: "minmax(0, 1fr) 360px",
          },
          gap: 3,
          alignItems: "start",
        }}
      >
        {/* Cart items */}
        <Stack spacing={2}>
          {cart.items.map((item) => {
            const stockExceeded = item.quantity > item.product.stock;
            const product = item.product;

            const image =
              product.images?.length > 0
                ? getImageUrl(product.images[0].imageUrl)
                : null;

            const discount =
              product.mrp > product.price
                ? Math.round(
                    ((product.mrp - product.price) / product.mrp) * 100,
                  )
                : 0;

            return (
              <Paper
                key={item.id}
                elevation={0}
                onClick={() => navigate(`/products/${item.product.id}`)}
                sx={{
                  p: 2.5,
                  border: "1px solid #E4DED1",
                  borderRadius: 2,
                  bgcolor: "#FFFFFF",
                  cursor: "pointer",
                }}
              >
                <Box
                  sx={{
                    display: "grid",
                    gridTemplateColumns: {
                      xs: "100px 1fr",
                      sm: "140px 1fr",
                    },
                    gap: 2.5,
                    alignItems: "start",
                  }}
                >
                  {/* Product image */}
                  <Box
                    sx={{
                      width: {
                        xs: 100,
                        sm: 140,
                      },
                      height: {
                        xs: 100,
                        sm: 140,
                      },
                      bgcolor: "#FAFAFA",
                      borderRadius: 1.5,
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      overflow: "hidden",
                      cursor: "pointer",
                    }}
                    onClick={() => navigate(`/products/${item.product.id}`)}
                  >
                    {image ? (
                      <Box
                        component="img"
                        src={image}
                        onError={handleImageError}
                        alt={product.name}
                        sx={{
                          width: "100%",
                          height: "100%",
                          objectFit: "contain",
                        }}
                      />
                    ) : (
                      <ShoppingCartOutlinedIcon
                        sx={{
                          fontSize: 40,
                          color: "#AAA",
                        }}
                      />
                    )}
                  </Box>

                  {/* Product details */}
                  <Box
                    sx={{
                      alignSelf: "start",
                    }}
                  >
                    <Box
                      sx={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                      }}
                    >
                      <Box>
                        <Typography
                          sx={{
                            fontWeight: 700,
                            fontSize: "1.05rem",
                            color: "#183F38",
                            mb: 0.7,
                          }}
                        >
                          {product.name}
                        </Typography>
                        <Typography
                          sx={{
                            color: "#777",
                            fontSize: "0.85rem",
                            mb: 1,
                          }}
                        >
                          {product.parentCategoryName
                            ? `${product.parentCategoryName} › `
                            : ""}
                          {product.categoryName}
                        </Typography>

                        <Typography
                          sx={{
                            color: stockExceeded
                              ? "#D32F2F"
                              : product.stock > 0
                                ? "#198754"
                                : "#C62828",
                            fontSize: "0.82rem",
                            fontWeight: 600,
                            mb: 1.2,
                          }}
                        >
                          {stockExceeded
                            ? `Only ${product.stock} available`
                            : product.stock > 0
                              ? "In Stock"
                              : "Out of Stock"}
                        </Typography>

                        {stockExceeded && (
                          <Typography
                            sx={{
                              color: "#D32F2F",
                              fontSize: "0.8rem",
                              fontWeight: 700,
                              mt: 0.5,
                            }}
                          >
                            Only {item.product.stock} available. You have{" "}
                            {item.quantity} in your cart. Please reduce the
                            quantity by {item.quantity - item.product.stock}.
                          </Typography>
                        )}
                      </Box>
                      <Box
                        sx={{
                          minWidth: "150px",
                          display: "flex",
                          flexDirection: "column",
                          alignItems: "flex-end",
                          flexShrink: 0,
                        }}
                      >
                        <Stack
                          direction="row"
                          spacing={1}
                          alignItems="center"
                          justifyContent="flex-end"
                          sx={{
                            whiteSpace: "nowrap",
                          }}
                        >
                          {product.mrp > product.price && (
                            <Typography
                              sx={{
                                color: "#cc0c39",
                                fontSize: "1.2rem",
                              }}
                            >
                              - {discount}% off
                            </Typography>
                          )}

                          <Typography
                            sx={{
                              fontSize: "1rem",
                              fontWeight: 700,
                            }}
                          >
                            ₹{product.price.toLocaleString()}
                          </Typography>
                        </Stack>

                        {product.mrp > product.price && (
                          <Stack
                            direction="row"
                            spacing={0.5}
                            alignItems="center"
                            justifyContent="flex-end"
                            sx={{
                              mt: 0.5,
                              whiteSpace: "nowrap",
                            }}
                          >
                            <Typography
                              sx={{
                                fontWeight: 700,
                                fontSize: "0.82rem",
                              }}
                            >
                              M.R.P.:
                            </Typography>
                            <Typography
                              sx={{
                                textDecoration: "line-through",
                                color: "#888",
                                fontSize: "0.9rem",
                              }}
                            >
                              ₹{product.mrp.toLocaleString()}
                            </Typography>
                          </Stack>
                        )}
                      </Box>
                    </Box>
                    {/* <Divider
                      sx={{
                        my: 1.5,
                      }}
                    /> */}
                    {/* Quantity / actions */}
                    <Stack
                      direction="row"
                      spacing={1}
                      alignItems="center"
                      flexWrap="wrap"
                    >
                      <Stack
                        direction="row"
                        alignItems="center"
                        justifyContent="space-between"
                        sx={{
                          border: "1px solid #D8D1C4",
                          borderRadius: "20px",
                          height: "100%",
                          width: 100,
                          px: 0.25,
                        }}
                      >
                        <IconButton
                          size="small"
                          onClick={(event) => {
                            event.stopPropagation();
                            handleQuantityChange(item, item.quantity - 1);
                          }}
                        >
                          <RemoveIcon fontSize="small" />
                        </IconButton>

                        <Typography
                          sx={{
                            minWidth: 35,
                            display: "flex",
                            justifyContent: "center",
                            alignItems: "center",
                            fontWeight: 600,
                          }}
                        >
                          {item.quantity}
                        </Typography>

                        <IconButton
                          size="small"
                          onClick={(event) => {
                            event.stopPropagation();
                            handleQuantityChange(item, item.quantity + 1);
                          }}
                          disabled={item.quantity >= item.product.stock}
                        >
                          <AddIcon fontSize="small" />
                        </IconButton>
                      </Stack>

                      <Button
                        size="small"
                        onClick={(event) => {
                          event.stopPropagation();
                          handleRemoveItem(item.id);
                        }}
                        sx={{
                          color: "#1B3A3A",
                          textTransform: "none",
                          padding: "0px",
                          fontSize: "0.82rem",
                        }}
                      >
                        Delete
                      </Button>

                      <Divider
                        orientation="vertical"
                        flexItem
                        sx={{
                          height: "18px",
                          alignSelf: "center",
                          borderColor: "#D9D3C8",
                          mx: 0.5,
                        }}
                      />
                      <Button
                        size="small"
                        onClick={(event) => {
                          event.stopPropagation();
                          handleSaveForLater(item);
                        }}
                        sx={{
                          color: "#1B3A3A",
                          textTransform: "none",
                          padding: "0px",
                          fontSize: "0.82rem",
                        }}
                      >
                        Save for later
                      </Button>
                    </Stack>

                    {quantityErrors[item.id] && (
                      <Typography
                        variant="caption"
                        sx={{
                          display: "block",
                          mt: 0.5,
                          color: "#D32F2F",
                          fontWeight: 600,
                        }}
                      >
                        {quantityErrors[item.id]}
                      </Typography>
                    )}
                  </Box>
                </Box>
              </Paper>
            );
          })}
        </Stack>

        {/* Order summary */}
        <Paper
          elevation={0}
          sx={{
            p: 3,
            border: "1px solid #E4DED1",
            borderRadius: 2,
            bgcolor: "#FFFFFF",
            position: {
              lg: "sticky",
            },
            top: {
              lg: 90,
            },
          }}
        >
          <Typography
            sx={{
              fontWeight: 700,
              fontSize: "1.2rem",
              mb: 2,
            }}
          >
            Order Summary
          </Typography>

          <Stack spacing={1.5}>
            <Stack
              direction="row"
              sx={{
                display: "flex",
                justifyContent: "space-between",
              }}
            >
              <Typography>MRP</Typography>

              <Typography>₹{totalMrp.toLocaleString()}</Typography>
            </Stack>

            <Stack
              direction="row"
              sx={{
                display: "flex",
                justifyContent: "space-between",
              }}
            >
              <Typography>Discount</Typography>

              <Typography
                sx={{
                  color: "#198754",
                }}
              >
                -₹{savings.toLocaleString()}
              </Typography>
            </Stack>

            <Stack
              direction="row"
              sx={{
                display: "flex",
                justifyContent: "space-between",
              }}
            >
              <Typography>Delivery</Typography>

              <Typography
                sx={{
                  color: "#198754",
                  fontWeight: 600,
                }}
              >
                FREE
              </Typography>
            </Stack>

            <Divider />

            <Stack
              direction="row"
              sx={{
                display: "flex",
                justifyContent: "space-between",
              }}
            >
              <Typography
                sx={{
                  fontWeight: 700,
                  fontSize: "1.1rem",
                }}
              >
                Total
              </Typography>

              <Typography
                sx={{
                  fontWeight: 700,
                  fontSize: "1.1rem",
                }}
              >
                ₹{subtotal.toLocaleString()}
              </Typography>
            </Stack>
          </Stack>

          <Button
            fullWidth
            variant="contained"
            onClick={() => navigate("/checkout")}
            sx={{
              mt: 3,
              py: 1.5,
              bgcolor: "#D5A129",
              color: "#FFFFFF",
              fontWeight: 700,
              "&:hover": {
                bgcolor: "#B8891F",
              },
            }}
          >
            Proceed to Checkout
          </Button>
        </Paper>
      </Box>
    </Box>
  );
};

export default CartPage;
