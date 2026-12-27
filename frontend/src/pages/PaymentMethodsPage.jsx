import { useState } from "react";
import {
  Box,
  Breadcrumbs,
  Button,
  Checkbox,
  Container,
  FormControlLabel,
  Link as MuiLink,
  MenuItem,
  Paper,
  Radio,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import {
  AccountBalanceOutlined,
  AddRounded,
  ArrowBackRounded,
  CreditCardOutlined,
  LockOutlined,
  PhoneAndroidOutlined,
  ReceiptLongOutlined,
  ReplayRounded,
  VerifiedUserOutlined,
} from "@mui/icons-material";
import { Link as RouterLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import {
  loadMethods,
  loadPreferredProvider,
  saveMethods,
  savePreferredProvider,
} from "../utils/paymentPrefs";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  border: "#DDD6C8",
  muted: "#6B665C",
  text: "#27231E",
  softGreen: "#E9F6EF",
  green: "#16824A",
  red: "#B3261E",
};

const NETWORKS = ["Visa", "Mastercard", "RuPay", "American Express", "Other"];
const BRAND_COLOR = {
  Visa: "#1A3FA6",
  Mastercard: "#C2410C",
  RuPay: "#0B7A4B",
  "American Express": "#0E6BA8",
  Other: "#4B5563",
};

const linkBtnSx = {
  textTransform: "none",
  fontWeight: 600,
  fontSize: 14,
  minWidth: 0,
  p: 0,
  color: COLORS.ink,
  "&:hover": { backgroundColor: "transparent", textDecoration: "underline" },
};
const fieldSx = { "& .MuiOutlinedInput-root": { borderRadius: 1.5, backgroundColor: "#fff" } };
const primaryBtnSx = {
  px: 4,
  py: 1.1,
  textTransform: "none",
  fontWeight: 700,
  borderRadius: 5,
  boxShadow: "none",
  backgroundColor: COLORS.gold,
  color: "#2C271F",
  "&:hover": { backgroundColor: "#D59418", boxShadow: "none" },
};
const cancelBtnSx = {
  px: 3,
  textTransform: "none",
  fontWeight: 600,
  borderRadius: 5,
  color: COLORS.text,
  border: `1px solid ${COLORS.border}`,
};

const EMPTY_CARD = { network: "Visa", holder: "", last4: "", month: "", year: "" };
const EMPTY_UPI = { upiId: "", nickname: "" };

function cardErrors(f) {
  const e = {};
  if (!f.holder.trim()) e.holder = "Enter the name on the card";
  if (!/^\d{4}$/.test(f.last4)) e.last4 = "Enter the last 4 digits";
  const month = Number(f.month);
  if (!(month >= 1 && month <= 12)) e.month = "MM";
  const year = Number(f.year);
  const now = new Date();
  if (!/^\d{4}$/.test(f.year) || year < now.getFullYear() || year > now.getFullYear() + 20)
    e.year = "YYYY";
  else if (!e.month && year === now.getFullYear() && month < now.getMonth() + 1)
    e.month = "Expired";
  return e;
}

function upiErrors(f) {
  const e = {};
  if (!/^[a-zA-Z0-9.\-_]{2,}@[a-zA-Z]{2,}$/.test(f.upiId.trim()))
    e.upiId = "Enter a valid UPI ID, e.g. name@okbank";
  return e;
}

function MethodForm({ kind, onCancel, onSave, isFirst }) {
  const isCard = kind === "card";
  const [form, setForm] = useState(isCard ? EMPTY_CARD : EMPTY_UPI);
  const [errors, setErrors] = useState({});
  const [makeDefault, setMakeDefault] = useState(isFirst);

  const change = (event) => {
    const { name, value } = event.target;
    setForm((c) => ({ ...c, [name]: value }));
    if (errors[name]) setErrors((c) => ({ ...c, [name]: undefined }));
  };
  const digits = (max) => (event) => {
    event.target.value = event.target.value.replace(/\D/g, "").slice(0, max);
    change(event);
  };

  const submit = (event) => {
    event.preventDefault();
    const found = isCard ? cardErrors(form) : upiErrors(form);
    setErrors(found);
    if (Object.keys(found).length) return;
    onSave(
      isCard
        ? {
            type: "card",
            network: form.network,
            holder: form.holder.trim(),
            last4: form.last4,
            expiry: `${String(Number(form.month)).padStart(2, "0")}/${form.year}`,
          }
        : { type: "upi", upiId: form.upiId.trim().toLowerCase(), nickname: form.nickname.trim() },
      makeDefault,
    );
  };

  const field = (name, label, extra = {}) => (
    <TextField
      name={name}
      label={label}
      value={form[name]}
      onChange={change}
      error={Boolean(errors[name])}
      helperText={errors[name]}
      size="small"
      fullWidth
      sx={fieldSx}
      {...extra}
    />
  );

  return (
    <Paper
      component="form"
      noValidate
      onSubmit={submit}
      elevation={0}
      sx={{ maxWidth: 640, p: { xs: 2.5, md: 4 }, borderRadius: 2, border: `1px solid ${COLORS.border}`, backgroundColor: "#fff" }}
    >
      <Typography component="h2" sx={{ fontSize: 22, fontWeight: 700, color: COLORS.text }}>
        {isCard ? "Add a card" : "Add a UPI ID"}
      </Typography>
      <Box
        sx={{
          mt: 1.5,
          mb: 3,
          p: 1.5,
          display: "flex",
          gap: 1.25,
          borderRadius: 1.5,
          fontSize: 13,
          color: COLORS.muted,
          backgroundColor: COLORS.softGreen,
        }}
      >
        <LockOutlined sx={{ fontSize: 18, color: COLORS.green, mt: "2px" }} />
        <span>
          {isCard
            ? "For your safety we save only the card network, last 4 digits and expiry as a reference. We never ask for or store the full card number or CVV. You enter them securely on Stripe or Razorpay when you pay."
            : "A UPI ID is saved as a reference only. You approve every payment in your own UPI app."}
        </span>
      </Box>

      <Stack spacing={2.25}>
        {isCard ? (
          <>
            <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
              {field("network", "Card network", { select: true, children: NETWORKS.map((n) => <MenuItem key={n} value={n}>{n}</MenuItem>) })}
              {field("last4", "Last 4 digits *", { onChange: digits(4), inputProps: { inputMode: "numeric" }, placeholder: "1234" })}
            </Box>
            {field("holder", "Name on card *")}
            <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: "1fr 1fr" }}>
              {field("month", "Expiry month *", { onChange: digits(2), inputProps: { inputMode: "numeric" }, placeholder: "MM" })}
              {field("year", "Expiry year *", { onChange: digits(4), inputProps: { inputMode: "numeric" }, placeholder: "YYYY" })}
            </Box>
          </>
        ) : (
          <>
            {field("upiId", "UPI ID *", { placeholder: "name@okbank" })}
            {field("nickname", "Nickname (optional)", { placeholder: "E.g. My GPay" })}
          </>
        )}
        <FormControlLabel
          control={
            <Checkbox
              checked={makeDefault}
              disabled={isFirst}
              onChange={(e) => setMakeDefault(e.target.checked)}
              sx={{ color: COLORS.ink, "&.Mui-checked": { color: COLORS.ink } }}
            />
          }
          label="Make this my default payment method"
        />
      </Stack>

      <Stack direction="row" spacing={1.5} sx={{ mt: 3.5 }}>
        <Button type="submit" variant="contained" sx={primaryBtnSx}>
          {isCard ? "Save card" : "Save UPI ID"}
        </Button>
        <Button onClick={onCancel} sx={cancelBtnSx}>
          Cancel
        </Button>
      </Stack>
    </Paper>
  );
}

function AddTile({ label, onClick }) {
  return (
    <Box
      component="button"
      type="button"
      onClick={onClick}
      sx={{
        minHeight: 170,
        cursor: "pointer",
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        gap: 0.5,
        borderRadius: 2,
        border: `2px dashed ${COLORS.border}`,
        backgroundColor: "transparent",
        color: COLORS.muted,
        font: "inherit",
        "&:hover": { borderColor: COLORS.ink, color: COLORS.ink, backgroundColor: "#fff" },
      }}
    >
      <AddRounded sx={{ fontSize: 40 }} />
      <Typography sx={{ fontSize: 16, fontWeight: 700 }}>{label}</Typography>
    </Box>
  );
}

function MethodCard({ method, isDefault, onDefault, onRemove }) {
  const isCard = method.type === "card";
  return (
    <Paper
      elevation={0}
      sx={{ borderRadius: 2, overflow: "hidden", border: `1px solid ${isDefault ? COLORS.ink : COLORS.border}`, backgroundColor: "#fff", display: "flex", flexDirection: "column" }}
    >
      <Box sx={{ px: 2, py: 0.9, minHeight: 34, display: "flex", alignItems: "center", borderBottom: `1px solid ${COLORS.border}`, backgroundColor: isDefault ? COLORS.softGreen : "#FAF8F2" }}>
        <Typography sx={{ fontSize: 13, fontWeight: 700, color: isDefault ? COLORS.green : COLORS.muted }}>
          {isDefault ? "● Default" : isCard ? "Card" : "UPI"}
        </Typography>
      </Box>
      <Box sx={{ p: 2, flex: 1 }}>
        {isCard ? (
          <>
            <Stack direction="row" spacing={1.25} alignItems="center">
              <Box sx={{ px: 1, py: 0.25, borderRadius: 1, fontSize: 12, fontWeight: 800, color: "#fff", backgroundColor: BRAND_COLOR[method.network] || BRAND_COLOR.Other }}>
                {method.network}
              </Box>
              <Typography sx={{ fontWeight: 700, letterSpacing: 1 }}>•••• {method.last4}</Typography>
            </Stack>
            <Typography sx={{ fontSize: 14, color: COLORS.text, mt: 1.25 }}>{method.holder}</Typography>
            <Typography sx={{ fontSize: 13, color: COLORS.muted }}>Expires {method.expiry}</Typography>
          </>
        ) : (
          <>
            <Stack direction="row" spacing={1.25} alignItems="center">
              <PhoneAndroidOutlined sx={{ color: COLORS.ink }} />
              <Typography sx={{ fontWeight: 700, wordBreak: "break-all" }}>{method.upiId}</Typography>
            </Stack>
            {method.nickname && (
              <Typography sx={{ fontSize: 13, color: COLORS.muted, mt: 1 }}>{method.nickname}</Typography>
            )}
          </>
        )}
      </Box>
      <Stack direction="row" divider={<Box sx={{ width: "1px", backgroundColor: COLORS.border }} />} spacing={1.5} sx={{ px: 2, py: 1.5, borderTop: `1px solid ${COLORS.border}` }}>
        <Button sx={{ ...linkBtnSx, color: COLORS.red }} onClick={onRemove}>Remove</Button>
        {!isDefault && <Button sx={linkBtnSx} onClick={onDefault}>Set as Default</Button>}
      </Stack>
    </Paper>
  );
}

const PROVIDERS = [
  { value: "STRIPE", title: "Stripe", text: "Credit and debit cards on Stripe's secure page", Icon: CreditCardOutlined },
  { value: "RAZORPAY", title: "Razorpay", text: "UPI apps, netbanking, wallets and cards", Icon: AccountBalanceOutlined },
];

export default function PaymentMethodsPage() {
  const { user } = useAuth();
  const [methods, setMethods] = useState(() => loadMethods(user));
  const [defaultId, setDefaultId] = useState(
    () => loadMethods(user).find((m) => m.isDefault)?.id || "",
  );
  const [provider, setProvider] = useState(() => loadPreferredProvider(user) || "STRIPE");
  const [mode, setMode] = useState(null); // null | "card" | "upi"
  const [notice, setNotice] = useState("");

  const flash = (message) => {
    setNotice(message);
    setTimeout(() => setNotice(""), 3500);
  };

  const persist = (list, newDefault) => {
    const withDefault = list.map((m) => ({ ...m, isDefault: m.id === newDefault }));
    setMethods(withDefault);
    setDefaultId(newDefault);
    saveMethods(user, withDefault);
  };

  const cards = methods.filter((m) => m.type === "card");
  const upis = methods.filter((m) => m.type === "upi");

  const handleSave = (data, makeDefault) => {
    const id = `pm_${Date.now()}`;
    const list = [...methods, { ...data, id }];
    persist(list, makeDefault || !defaultId ? id : defaultId);
    setMode(null);
    flash(data.type === "card" ? "Card saved" : "UPI ID saved");
  };

  const handleRemove = (method) => {
    if (!window.confirm("Remove this payment method?")) return;
    const list = methods.filter((m) => m.id !== method.id);
    persist(list, method.id === defaultId ? list[0]?.id || "" : defaultId);
    flash("Payment method removed");
  };

  const handleProvider = (value) => {
    setProvider(value);
    savePreferredProvider(user, value);
    flash(`${value === "STRIPE" ? "Stripe" : "Razorpay"} will be pre-selected at checkout`);
  };

  const grid = { display: "grid", gap: 2.5, gridTemplateColumns: { xs: "1fr", sm: "repeat(2, 1fr)", md: "repeat(3, 1fr)" } };
  const sectionTitle = (text, hint) => (
    <Box sx={{ mt: 4, mb: 2 }}>
      <Typography sx={{ fontSize: 20, fontWeight: 700, color: COLORS.text }}>{text}</Typography>
      {hint && <Typography sx={{ fontSize: 14, color: COLORS.muted }}>{hint}</Typography>}
    </Box>
  );

  return (
    <Box sx={{ backgroundColor: "#F7F4EC", minHeight: "70vh" }}>
      <Container maxWidth="lg" sx={{ py: { xs: 2.5, md: 4 } }}>
        <Breadcrumbs sx={{ fontSize: 14, mb: 1.5 }}>
          <MuiLink component={RouterLink} to="/profile" underline="hover" color="inherit">Your Account</MuiLink>
          <Typography sx={{ fontSize: 14, color: "#B12704" }}>
            {mode ? (mode === "card" ? "Add a card" : "Add a UPI ID") : "Payment Methods"}
          </Typography>
        </Breadcrumbs>

        {mode ? (
          <>
            <Button startIcon={<ArrowBackRounded />} onClick={() => setMode(null)} sx={{ ...linkBtnSx, mb: 2 }}>
              Back to payment methods
            </Button>
            <MethodForm kind={mode} isFirst={methods.length === 0} onCancel={() => setMode(null)} onSave={handleSave} />
          </>
        ) : (
          <>
            <Stack direction={{ xs: "column", sm: "row" }} justifyContent="space-between" alignItems={{ xs: "flex-start", sm: "center" }} spacing={1} sx={{ mb: 1 }}>
              <Typography component="h1" sx={{ fontSize: { xs: 26, md: 32 }, fontWeight: 400, color: COLORS.text }}>
                Your Payment Methods
              </Typography>
              <Button component={RouterLink} to="/payment-history" startIcon={<ReceiptLongOutlined />} sx={linkBtnSx}>
                View payment history
              </Button>
            </Stack>

            {notice && (
              <Box role="status" sx={{ my: 2, px: 2, py: 1.25, borderRadius: 1.5, fontWeight: 600, fontSize: 14, color: COLORS.green, backgroundColor: COLORS.softGreen, border: `1px solid ${COLORS.green}33` }}>
                ✓ {notice}
              </Box>
            )}

            {sectionTitle("Credit & debit cards", "Cards you use often, kept as a quick reference.")}
            <Box sx={grid}>
              <AddTile label="Add a card" onClick={() => setMode("card")} />
              {cards.map((m) => (
                <MethodCard key={m.id} method={m} isDefault={m.id === defaultId} onDefault={() => { persist(methods, m.id); flash("Default payment method changed"); }} onRemove={() => handleRemove(m)} />
              ))}
            </Box>

            {sectionTitle("UPI IDs", "Your UPI handles, for quick reference when paying with Razorpay.")}
            <Box sx={grid}>
              <AddTile label="Add a UPI ID" onClick={() => setMode("upi")} />
              {upis.map((m) => (
                <MethodCard key={m.id} method={m} isDefault={m.id === defaultId} onDefault={() => { persist(methods, m.id); flash("Default payment method changed"); }} onRemove={() => handleRemove(m)} />
              ))}
            </Box>

            {sectionTitle("Preferred way to pay", "This option is pre-selected when you check out. You can still change it for any order.")}
            <Paper elevation={0} sx={{ maxWidth: 640, borderRadius: 2, border: `1px solid ${COLORS.border}`, overflow: "hidden" }}>
              {PROVIDERS.map(({ value, title, text, Icon }, index) => (
                <Box
                  key={value}
                  onClick={() => handleProvider(value)}
                  sx={{ display: "flex", alignItems: "center", gap: 1.5, p: 2, cursor: "pointer", borderTop: index ? `1px solid ${COLORS.border}` : "none", backgroundColor: provider === value ? COLORS.softGreen : "#fff" }}
                >
                  <Radio checked={provider === value} sx={{ p: 0, color: COLORS.ink, "&.Mui-checked": { color: COLORS.ink } }} />
                  <Icon sx={{ color: COLORS.ink }} />
                  <Box>
                    <Typography sx={{ fontWeight: 700, fontSize: 15 }}>{title}</Typography>
                    <Typography sx={{ fontSize: 13, color: COLORS.muted }}>{text}</Typography>
                  </Box>
                </Box>
              ))}
            </Paper>

            {sectionTitle("How your payments stay safe")}
            <Box sx={{ display: "grid", gap: 2.5, gridTemplateColumns: { xs: "1fr", md: "repeat(3, 1fr)" }, maxWidth: 960 }}>
              {[
                { title: "No card numbers or CVV stored", text: "Full card and UPI details are entered only on Stripe or Razorpay.", Icon: LockOutlined },
                { title: "Refunds go back to the source", text: "Cancelled paid orders and approved returns are refunded to the method you paid with.", Icon: ReplayRounded },
                { title: "Every payment is verified", text: "An order is confirmed only after the payment provider confirms it.", Icon: VerifiedUserOutlined },
              ].map(({ title, text, Icon }) => (
                <Stack key={title} direction="row" spacing={1.5} alignItems="flex-start">
                  <Icon sx={{ color: COLORS.ink }} />
                  <Box>
                    <Typography sx={{ fontWeight: 700, fontSize: 14 }}>{title}</Typography>
                    <Typography sx={{ fontSize: 13, color: COLORS.muted }}>{text}</Typography>
                  </Box>
                </Stack>
              ))}
            </Box>
          </>
        )}
      </Container>
    </Box>
  );
}
