import { useMemo, useState } from "react";
import {
  Accordion,
  AccordionDetails,
  AccordionSummary,
  Box,
  Button,
  Container,
  InputAdornment,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import {
  AssignmentReturnOutlined,
  ExpandMoreRounded,
  LocalShippingOutlined,
  PlaceOutlined,
  SearchRounded,
  SmartToyOutlined,
  CreditCardOutlined,
  ManageAccountsOutlined,
  Inventory2Outlined,
} from "@mui/icons-material";
import { useNavigate } from "react-router-dom";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  paper: "#FFFCF5",
  border: "#E5DDD0",
  muted: "#756F64",
};

const openAssistant = (prefill) =>
  window.dispatchEvent(new CustomEvent("open-support-chat", { detail: { prefill } }));

// Answers below describe how this marketplace actually behaves:
// free delivery, 7-day return window after delivery, cancel before shipping.
const FAQ = [
  {
    category: "Orders & delivery",
    Icon: LocalShippingOutlined,
    items: [
      {
        q: "How do I track my order?",
        a: "Open My Orders and choose View Details on the order. The tracking timeline shows each step (placed, confirmed, shipped, out for delivery, delivered) with the carrier and tracking number once it ships.",
      },
      {
        q: "Is delivery free?",
        a: "Yes. Delivery is free on every order. The order summary in your cart shows Delivery: FREE.",
      },
      {
        q: "Can I cancel an order?",
        a: "You can cancel an order until it ships. Unpaid orders are cancelled straight away. If you already paid, the amount is refunded to your original payment method. Once an order is shipped, you can return it after delivery instead.",
      },
      {
        q: "My payment is still pending. What now?",
        a: "Open the order from My Orders and choose Continue payment (your dashboard also shows Complete payment for pending orders). Until the payment succeeds, the order stays in Pending Payment and is not shipped.",
      },
    ],
  },
  {
    category: "Returns & refunds",
    Icon: AssignmentReturnOutlined,
    items: [
      {
        q: "How do I return a product?",
        a: "Go to My Orders, open the delivered order and choose Request return and refund. Tell us the reason. The seller reviews it and approves a refund or rejects it with a note.",
      },
      {
        q: "How long do I have to return something?",
        a: "You have 7 days from the delivery date. Only delivered and paid orders can be returned.",
      },
      {
        q: "When will I get my refund?",
        a: "As soon as the seller approves your return, the refund is issued to the original payment method. You will see it under Notifications and on the order. Your bank may take a few working days to show it.",
      },
    ],
  },
  {
    category: "Payments",
    Icon: CreditCardOutlined,
    items: [
      {
        q: "Which payment methods can I use?",
        a: "Payments are processed securely through Stripe and Razorpay at checkout. You choose the method on the payment screen.",
      },
      {
        q: "Do you save my card details?",
        a: "No. Card details go directly to the payment provider and are never stored on this marketplace.",
      },
      {
        q: "How do I use a coupon?",
        a: "Enter the coupon code at checkout. Your available coupons are listed under Coupons in your account menu.",
      },
    ],
  },
  {
    category: "Account",
    Icon: ManageAccountsOutlined,
    items: [
      {
        q: "How do I change my delivery address?",
        a: "Open Addresses from your account menu to add, edit, delete or choose a default address. You can also click Deliver to at the top of any page.",
      },
      {
        q: "Where can I see and edit my reviews?",
        a: "Open My Reviews from your account menu. You can edit or delete any review, and see delivered products that are waiting for your review.",
      },
      {
        q: "How do I update my profile?",
        a: "Open My Profile or Account Settings from your account menu to update your name and contact details.",
      },
    ],
  },
];

export default function HelpSupportPage() {
  const navigate = useNavigate();
  const [query, setQuery] = useState("");
  const [expanded, setExpanded] = useState(false);

  const quickActions = [
    { label: "Track an order", hint: "See where your package is", Icon: LocalShippingOutlined, onClick: () => navigate("/orders") },
    { label: "Returns & refunds", hint: "Start a return from your orders", Icon: AssignmentReturnOutlined, onClick: () => navigate("/orders") },
    { label: "Your addresses", hint: "Add or change where we deliver", Icon: PlaceOutlined, onClick: () => navigate("/addresses") },
    { label: "Your orders", hint: "Invoices, status and details", Icon: Inventory2Outlined, onClick: () => navigate("/orders") },
  ];

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle) return FAQ;
    return FAQ.map((group) => ({
      ...group,
      items: group.items.filter(
        (item) => item.q.toLowerCase().includes(needle) || item.a.toLowerCase().includes(needle),
      ),
    })).filter((group) => group.items.length > 0);
  }, [query]);

  return (
    <Box>
      {/* Hero */}
      <Box
        sx={{
          background: "linear-gradient(135deg, #173F3D 0%, #25605B 100%)",
          color: "#FFFFFF",
          py: { xs: 5, md: 8 },
          px: 2,
        }}
      >
        <Container maxWidth="md" sx={{ textAlign: "center" }}>
          <Typography sx={{ fontSize: 12, letterSpacing: "0.2em", fontWeight: 700, opacity: 0.8 }}>
            HELP CENTRE
          </Typography>
          <Typography component="h1" sx={{ fontSize: { xs: 32, md: 46 }, fontWeight: 800, mt: 1 }}>
            How can we help you?
          </Typography>
          <Typography sx={{ mt: 1, mb: 3.5, opacity: 0.85 }}>
            Search answers about orders, returns, payments and your account.
          </Typography>

          <TextField
            fullWidth
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search for help, e.g. refund, tracking, coupon"
            InputProps={{
              startAdornment: (
                <InputAdornment position="start">
                  <SearchRounded sx={{ color: COLORS.muted }} />
                </InputAdornment>
              ),
              sx: { backgroundColor: "#FFFFFF", borderRadius: 3, fontSize: 16 },
            }}
            sx={{ maxWidth: 640, "& fieldset": { border: "none" } }}
          />
        </Container>
      </Box>

      <Container maxWidth="md" sx={{ py: { xs: 4, md: 6 } }}>
        {/* Quick actions */}
        {!query && (
          <Box
            sx={{
              display: "grid",
              gap: 2,
              mb: 5,
              mt: { xs: 0, md: -9 },
              position: "relative",
              gridTemplateColumns: { xs: "repeat(2, 1fr)", md: "repeat(4, 1fr)" },
            }}
          >
            {quickActions.map(({ label, hint, Icon, onClick }) => (
              <Paper
                key={label}
                elevation={0}
                onClick={onClick}
                sx={{
                  p: 2.5,
                  cursor: "pointer",
                  borderRadius: 3,
                  border: `1px solid ${COLORS.border}`,
                  backgroundColor: "#FFFFFF",
                  boxShadow: "0 8px 24px rgba(23,63,61,0.08)",
                  transition: "transform .15s, box-shadow .15s",
                  "&:hover": { transform: "translateY(-3px)", boxShadow: "0 14px 30px rgba(23,63,61,0.16)" },
                }}
              >
                <Box
                  sx={{
                    width: 44,
                    height: 44,
                    mb: 1.5,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    borderRadius: 2,
                    backgroundColor: "#E6F1EE",
                    color: COLORS.ink,
                  }}
                >
                  <Icon />
                </Box>
                <Typography sx={{ fontWeight: 800, color: COLORS.ink }}>{label}</Typography>
                <Typography sx={{ fontSize: 13, color: COLORS.muted, mt: 0.25 }}>{hint}</Typography>
              </Paper>
            ))}
          </Box>
        )}

        {/* FAQ */}
        {filtered.length === 0 ? (
          <Paper
            elevation={0}
            sx={{ p: 5, textAlign: "center", borderRadius: 4, border: `1px dashed ${COLORS.border}`, backgroundColor: COLORS.paper }}
          >
            <Typography sx={{ fontSize: 20, fontWeight: 800, color: COLORS.ink }}>
              No answers found for &ldquo;{query}&rdquo;
            </Typography>
            <Typography sx={{ color: COLORS.muted, mt: 0.5, mb: 3 }}>
              Try different words, or ask our assistant.
            </Typography>
            <Button
              variant="contained"
              startIcon={<SmartToyOutlined />}
              onClick={() => openAssistant(query)}
              sx={{
                textTransform: "none",
                fontWeight: 700,
                borderRadius: 2,
                backgroundColor: COLORS.ink,
                color: "#FFFFFF",
                boxShadow: "none",
                "&:hover": { backgroundColor: "#103331", boxShadow: "none" },
              }}
            >
              Ask the assistant
            </Button>
          </Paper>
        ) : (
          filtered.map(({ category, Icon, items }) => (
            <Box key={category} sx={{ mb: 4 }}>
              <Stack direction="row" spacing={1.25} alignItems="center" sx={{ mb: 1.5 }}>
                <Icon sx={{ color: COLORS.ink }} />
                <Typography sx={{ fontSize: 20, fontWeight: 800, color: COLORS.ink }}>
                  {category}
                </Typography>
              </Stack>

              {items.map((item) => (
                <Accordion
                  key={item.q}
                  disableGutters
                  elevation={0}
                  expanded={expanded === item.q}
                  onChange={(_, isOpen) => setExpanded(isOpen ? item.q : false)}
                  sx={{
                    mb: 1.25,
                    borderRadius: "14px !important",
                    border: `1px solid ${COLORS.border}`,
                    backgroundColor: "#FFFFFF",
                    "&::before": { display: "none" },
                  }}
                >
                  <AccordionSummary expandIcon={<ExpandMoreRounded />} sx={{ px: 2.5, py: 0.5 }}>
                    <Typography sx={{ fontWeight: 700, color: "#27231E" }}>{item.q}</Typography>
                  </AccordionSummary>
                  <AccordionDetails sx={{ px: 2.5, pb: 2.5 }}>
                    <Typography sx={{ color: "#4A453D", lineHeight: 1.7 }}>{item.a}</Typography>
                  </AccordionDetails>
                </Accordion>
              ))}
            </Box>
          ))
        )}

        {/* Still need help */}
        <Paper
          elevation={0}
          sx={{
            mt: 2,
            p: { xs: 3, md: 4 },
            borderRadius: 4,
            display: "flex",
            flexDirection: { xs: "column", sm: "row" },
            alignItems: { xs: "flex-start", sm: "center" },
            justifyContent: "space-between",
            gap: 2,
            backgroundColor: "#FFF7E3",
            border: "1px solid #F0D9A0",
          }}
        >
          <Box>
            <Typography sx={{ fontSize: 20, fontWeight: 800, color: COLORS.ink }}>
              Still need help?
            </Typography>
            <Typography sx={{ color: COLORS.muted }}>
              Our AI assistant can look up your orders and answer questions right away.
            </Typography>
          </Box>
          <Button
            variant="contained"
            startIcon={<SmartToyOutlined />}
            onClick={() => openAssistant()}
            sx={{
              flexShrink: 0,
              px: 3,
              py: 1.1,
              textTransform: "none",
              fontWeight: 800,
              borderRadius: 2,
              backgroundColor: COLORS.gold,
              color: "#2C271F",
              boxShadow: "none",
              "&:hover": { backgroundColor: "#D59418", boxShadow: "none" },
            }}
          >
            Chat with assistant
          </Button>
        </Paper>
      </Container>
    </Box>
  );
}
