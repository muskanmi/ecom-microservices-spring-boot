import { Box, Button, Container, Typography } from "@mui/material";
import { ArrowBackRounded, ConstructionOutlined } from "@mui/icons-material";
import { useNavigate } from "react-router-dom";

// Placeholder for account pages that are linked from the menu but not built
// yet, so the link shows a clear message instead of bouncing to the home page.
export default function ComingSoonPage({ title, description }) {
  const navigate = useNavigate();

  return (
    <Container maxWidth="sm" sx={{ py: { xs: 8, md: 12 }, textAlign: "center" }}>
      <Box
        sx={{
          width: 80,
          height: 80,
          mx: "auto",
          mb: 3,
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          borderRadius: "50%",
          backgroundColor: "#FFF4D8",
          color: "#B7791F",
        }}
      >
        <ConstructionOutlined sx={{ fontSize: 40 }} />
      </Box>
      <Typography component="h1" sx={{ fontSize: 32, fontWeight: 800, color: "#173F3D" }}>
        {title}
      </Typography>
      <Typography sx={{ color: "#756F64", mt: 1, mb: 4 }}>
        {description}
      </Typography>
      <Button
        variant="contained"
        startIcon={<ArrowBackRounded />}
        onClick={() => navigate("/dashboard")}
        sx={{
          textTransform: "none",
          fontWeight: 700,
          borderRadius: 2,
          px: 3,
          backgroundColor: "#173F3D",
          color: "#FFFFFF",
          boxShadow: "none",
          "&:hover": { backgroundColor: "#103331", boxShadow: "none" },
        }}
      >
        Back to dashboard
      </Button>
    </Container>
  );
}
