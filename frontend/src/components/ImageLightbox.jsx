import { useEffect, useState } from "react";
import { Box, Dialog, IconButton, Typography } from "@mui/material";
import { ChevronLeft, ChevronRight, Close } from "@mui/icons-material";

const ZOOM = 2.5;

/**
 * Full-screen picture viewer: arrows or the keyboard to move between pictures,
 * click the picture to zoom in and move the mouse to look around, Esc to close.
 */
export default function ImageLightbox({ open, images, index, onIndexChange, onClose, onError }) {
  const [zoomed, setZoomed] = useState(false);
  const [origin, setOrigin] = useState({ x: 50, y: 50 });

  const count = images.length;
  const current = images[index];

  const go = (step) => {
    setZoomed(false);
    onIndexChange((index + step + count) % count);
  };

  useEffect(() => {
    if (!open) return undefined;
    const onKey = (event) => {
      if (event.key === "ArrowRight") {
        setZoomed(false);
        onIndexChange((index + 1) % count);
      }
      if (event.key === "ArrowLeft") {
        setZoomed(false);
        onIndexChange((index - 1 + count) % count);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open, index, count, onIndexChange]);

  const move = (event) => {
    const rect = event.currentTarget.getBoundingClientRect();
    setOrigin({
      x: ((event.clientX - rect.left) / rect.width) * 100,
      y: ((event.clientY - rect.top) / rect.height) * 100,
    });
  };

  if (!current) return null;

  const arrowSx = {
    position: "absolute",
    top: "50%",
    transform: "translateY(-50%)",
    backgroundColor: "rgba(255,255,255,.95)",
    border: "1px solid #E1DACD",
    "&:hover": { backgroundColor: "#fff" },
    zIndex: 2,
  };

  return (
    <Dialog
      open={open}
      onClose={onClose}
      fullWidth
      maxWidth="xl"
      slotProps={{ paper: { sx: { backgroundColor: "#F7F4EC", borderRadius: 2, m: { xs: 1, md: 3 } } } }}
    >
      <Box sx={{ display: "flex", alignItems: "center", justifyContent: "space-between", px: 2.5, py: 1.5 }}>
        <Typography sx={{ fontWeight: 700, color: "#162A32" }}>
          {index + 1} / {count}
          <Box component="span" sx={{ ml: 2, fontWeight: 400, fontSize: 13, color: "#6F766F" }}>
            Click the picture to zoom, move the mouse to look around
          </Box>
        </Typography>
        <IconButton onClick={onClose} aria-label="Close">
          <Close />
        </IconButton>
      </Box>

      <Box
        onClick={() => setZoomed((value) => !value)}
        onMouseMove={zoomed ? move : undefined}
        sx={{
          position: "relative",
          height: { xs: "55vh", md: "68vh" },
          overflow: "hidden",
          cursor: zoomed ? "zoom-out" : "zoom-in",
          backgroundColor: "#FFFFFF",
          mx: 2.5,
          borderRadius: 1.5,
          border: "1px solid #E8E1D5",
        }}
      >
        <Box
          component="img"
          src={current.url}
          alt={current.alt}
          onError={onError}
          draggable={false}
          sx={{
            width: "100%",
            height: "100%",
            objectFit: "contain",
            p: 2,
            userSelect: "none",
            transform: zoomed ? `scale(${ZOOM})` : "scale(1)",
            transformOrigin: `${origin.x}% ${origin.y}%`,
            transition: zoomed ? "transform .15s ease-out" : "transform .25s ease",
          }}
        />
        {count > 1 && (
          <>
            <IconButton
              aria-label="Previous picture"
              onClick={(event) => { event.stopPropagation(); go(-1); }}
              sx={{ ...arrowSx, left: 12 }}
            >
              <ChevronLeft />
            </IconButton>
            <IconButton
              aria-label="Next picture"
              onClick={(event) => { event.stopPropagation(); go(1); }}
              sx={{ ...arrowSx, right: 12 }}
            >
              <ChevronRight />
            </IconButton>
          </>
        )}
      </Box>

      {count > 1 && (
        <Box sx={{ display: "flex", justifyContent: "center", gap: 1.2, p: 2, flexWrap: "wrap" }}>
          {images.map((image, i) => (
            <Box
              key={image.url}
              onClick={() => { setZoomed(false); onIndexChange(i); }}
              sx={{
                width: 64,
                height: 64,
                borderRadius: 1.5,
                overflow: "hidden",
                cursor: "pointer",
                backgroundColor: "#fff",
                border: i === index ? "2px solid #E9B44C" : "1px solid #DDD6CA",
              }}
            >
              <Box
                component="img"
                src={image.url}
                alt={image.alt}
                onError={onError}
                sx={{ width: "100%", height: "100%", objectFit: "contain", p: 0.5 }}
              />
            </Box>
          ))}
        </Box>
      )}
    </Dialog>
  );
}
