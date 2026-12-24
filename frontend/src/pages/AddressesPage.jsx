import { useMemo, useState } from "react";
import {
  Box,
  Breadcrumbs,
  Button,
  Checkbox,
  Container,
  FormControlLabel,
  Link as MuiLink,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import {
  AddRounded,
  ArrowBackRounded,
  HomeOutlined,
  PlaceOutlined,
  WorkOutlineOutlined,
  LockOutlined,
  LocalShippingOutlined,
} from "@mui/icons-material";
import { Link as RouterLink, useOutletContext } from "react-router-dom";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  paper: "#FFFFFF",
  border: "#DDD6C8",
  muted: "#6B665C",
  text: "#27231E",
  softGreen: "#E9F6EF",
  green: "#16824A",
  red: "#B3261E",
};

const TYPES = [
  { value: "Home", Icon: HomeOutlined },
  { value: "Work", Icon: WorkOutlineOutlined },
  { value: "Other", Icon: PlaceOutlined },
];

const EMPTY_FORM = {
  fullName: "",
  phone: "",
  pincode: "",
  addressLine: "",
  landmark: "",
  city: "",
  state: "",
  addressType: "Home",
};

const fieldSx = {
  "& .MuiOutlinedInput-root": { borderRadius: 1.5, backgroundColor: "#FFFFFF" },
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

function validate(form) {
  const errors = {};
  if (!form.fullName.trim()) errors.fullName = "Enter the recipient's name";
  if (!/^[6-9]\d{9}$/.test(form.phone.trim()))
    errors.phone = "Enter a valid 10-digit mobile number";
  if (!/^\d{6}$/.test(form.pincode.trim()))
    errors.pincode = "Enter a valid 6-digit PIN code";
  if (!form.addressLine.trim()) errors.addressLine = "Enter your flat, house no. or street";
  if (!form.city.trim()) errors.city = "Enter your city";
  if (!form.state.trim()) errors.state = "Enter your state";
  return errors;
}

function AddressForm({ initial, isEdit, isFirst, onCancel, onSave }) {
  const [form, setForm] = useState(initial);
  const [errors, setErrors] = useState({});
  const [makeDefault, setMakeDefault] = useState(isFirst || !isEdit);

  const change = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
    if (errors[name]) setErrors((current) => ({ ...current, [name]: undefined }));
  };

  const numeric = (event) => {
    const max = event.target.name === "pincode" ? 6 : 10;
    event.target.value = event.target.value.replace(/\D/g, "").slice(0, max);
    change(event);
  };

  const submit = (event) => {
    event.preventDefault();
    const found = validate(form);
    setErrors(found);
    if (Object.keys(found).length) return;
    onSave(
      {
        ...form,
        fullName: form.fullName.trim(),
        phone: form.phone.trim(),
        pincode: form.pincode.trim(),
        addressLine: form.addressLine.trim(),
        landmark: form.landmark.trim(),
        city: form.city.trim(),
        state: form.state.trim(),
      },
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
      sx={{
        maxWidth: 760,
        p: { xs: 2.5, md: 4 },
        borderRadius: 2,
        border: `1px solid ${COLORS.border}`,
        backgroundColor: COLORS.paper,
      }}
    >
      <Typography component="h2" sx={{ fontSize: 22, fontWeight: 700, color: COLORS.text }}>
        {isEdit ? "Edit address" : "Add a new address"}
      </Typography>
      <Typography sx={{ color: COLORS.muted, fontSize: 14, mb: 3 }}>
        Fields marked * are required.
      </Typography>

      <Stack spacing={2.25}>
        <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
          {field("fullName", "Full name *")}
          {field("phone", "Mobile number *", {
            onChange: numeric,
            inputProps: { inputMode: "numeric" },
            placeholder: "10-digit mobile number",
          })}
        </Box>

        <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
          {field("pincode", "PIN code *", {
            onChange: numeric,
            inputProps: { inputMode: "numeric" },
            placeholder: "6 digits",
          })}
          {field("landmark", "Landmark (optional)", {
            placeholder: "E.g. near metro station",
          })}
        </Box>

        {field("addressLine", "Flat, house no., building, street *", { multiline: true, minRows: 2 })}

        <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" } }}>
          {field("city", "Town / City *")}
          {field("state", "State *")}
        </Box>

        <Box>
          <Typography sx={{ fontSize: 14, fontWeight: 600, color: COLORS.text, mb: 1 }}>
            Address type
          </Typography>
          <Stack direction="row" spacing={1.25} flexWrap="wrap" useFlexGap>
            {TYPES.map(({ value, Icon }) => {
              const active = form.addressType === value;
              return (
                <Button
                  key={value}
                  onClick={() => setForm((c) => ({ ...c, addressType: value }))}
                  startIcon={<Icon />}
                  sx={{
                    textTransform: "none",
                    fontWeight: 600,
                    borderRadius: 5,
                    px: 2,
                    border: `1.5px solid ${active ? COLORS.ink : COLORS.border}`,
                    backgroundColor: active ? COLORS.softGreen : "#FFFFFF",
                    color: COLORS.ink,
                    "&:hover": { backgroundColor: COLORS.softGreen },
                  }}
                >
                  {value}
                </Button>
              );
            })}
          </Stack>
        </Box>

        <FormControlLabel
          control={
            <Checkbox
              checked={makeDefault}
              disabled={isFirst}
              onChange={(e) => setMakeDefault(e.target.checked)}
              sx={{ color: COLORS.ink, "&.Mui-checked": { color: COLORS.ink } }}
            />
          }
          label="Make this my default address"
        />
      </Stack>

      <Stack direction="row" spacing={1.5} sx={{ mt: 3.5 }}>
        <Button
          type="submit"
          variant="contained"
          sx={{
            px: 4,
            py: 1.1,
            textTransform: "none",
            fontWeight: 700,
            borderRadius: 5,
            boxShadow: "none",
            backgroundColor: COLORS.gold,
            color: "#2C271F",
            "&:hover": { backgroundColor: "#D59418", boxShadow: "none" },
          }}
        >
          {isEdit ? "Update address" : "Save address"}
        </Button>
        <Button
          onClick={onCancel}
          sx={{
            px: 3,
            textTransform: "none",
            fontWeight: 600,
            borderRadius: 5,
            color: COLORS.text,
            border: `1px solid ${COLORS.border}`,
          }}
        >
          Cancel
        </Button>
      </Stack>
    </Paper>
  );
}

export default function AddressesPage() {
  const { addresses } = useOutletContext();
  const { savedAddresses, selectedAddressId, deleteAddress, selectAddress, saveAddress } = addresses;

  // null = list view, "new" = add form, otherwise the address being edited
  const [mode, setMode] = useState(null);
  const [notice, setNotice] = useState("");

  // default address first, like Amazon
  const ordered = useMemo(
    () =>
      [...savedAddresses].sort(
        (a, b) =>
          Number(String(b.id) === String(selectedAddressId)) -
          Number(String(a.id) === String(selectedAddressId)),
      ),
    [savedAddresses, selectedAddressId],
  );

  const flash = (message) => {
    setNotice(message);
    setTimeout(() => setNotice(""), 3500);
  };

  const handleSave = (data, makeDefault) => {
    const editing = mode && mode !== "new";
    saveAddress(editing ? { ...data, id: mode.id } : data, makeDefault);
    setMode(null);
    flash(editing ? "Address updated" : "Address saved");
  };

  const handleDelete = (address) => {
    if (window.confirm("Remove this address?")) {
      deleteAddress(address.id);
      flash("Address removed");
    }
  };

  const formOpen = mode !== null;

  return (
    <Box sx={{ backgroundColor: "#F7F4EC", minHeight: "70vh" }}>
      <Container maxWidth="lg" sx={{ py: { xs: 2.5, md: 4 } }}>
        <Breadcrumbs sx={{ fontSize: 14, mb: 1.5 }}>
          <MuiLink component={RouterLink} to="/profile" underline="hover" color="inherit">
            Your Account
          </MuiLink>
          <Typography sx={{ fontSize: 14, color: "#B12704" }}>
            {formOpen ? (mode === "new" ? "Add address" : "Edit address") : "Your Addresses"}
          </Typography>
        </Breadcrumbs>

        {formOpen ? (
          <>
            <Button
              startIcon={<ArrowBackRounded />}
              onClick={() => setMode(null)}
              sx={{ ...linkBtnSx, mb: 2 }}
            >
              Back to your addresses
            </Button>
            <AddressForm
              key={mode === "new" ? "new" : mode.id}
              initial={
                mode === "new"
                  ? { ...EMPTY_FORM, fullName: "" }
                  : { ...EMPTY_FORM, ...mode }
              }
              isEdit={mode !== "new"}
              isFirst={savedAddresses.length === 0}
              onCancel={() => setMode(null)}
              onSave={handleSave}
            />
          </>
        ) : (
          <>
            <Typography
              component="h1"
              sx={{ fontSize: { xs: 26, md: 32 }, fontWeight: 400, color: COLORS.text, mb: 3 }}
            >
              Your Addresses
            </Typography>

            {notice && (
              <Box
                role="status"
                sx={{
                  mb: 2.5,
                  px: 2,
                  py: 1.25,
                  borderRadius: 1.5,
                  fontWeight: 600,
                  fontSize: 14,
                  color: COLORS.green,
                  backgroundColor: COLORS.softGreen,
                  border: `1px solid ${COLORS.green}33`,
                }}
              >
                ✓ {notice}
              </Box>
            )}

            <Box
              sx={{
                display: "grid",
                gap: 2.5,
                gridTemplateColumns: { xs: "1fr", sm: "repeat(2, 1fr)", md: "repeat(3, 1fr)" },
              }}
            >
              <Box
                component="button"
                type="button"
                onClick={() => setMode("new")}
                sx={{
                  minHeight: 240,
                  cursor: "pointer",
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  justifyContent: "center",
                  gap: 1,
                  borderRadius: 2,
                  border: `2px dashed ${COLORS.border}`,
                  backgroundColor: "transparent",
                  color: COLORS.muted,
                  font: "inherit",
                  transition: "all .15s",
                  "&:hover": { borderColor: COLORS.ink, color: COLORS.ink, backgroundColor: "#FFFFFF" },
                }}
              >
                <AddRounded sx={{ fontSize: 48 }} />
                <Typography sx={{ fontSize: 20, fontWeight: 700 }}>Add address</Typography>
              </Box>

              {ordered.map((address) => {
                const isDefault = String(selectedAddressId) === String(address.id);
                return (
                  <Paper
                    key={address.id}
                    elevation={0}
                    sx={{
                      borderRadius: 2,
                      overflow: "hidden",
                      border: `1px solid ${COLORS.border}`,
                      backgroundColor: COLORS.paper,
                      display: "flex",
                      flexDirection: "column",
                    }}
                  >
                    <Box
                      sx={{
                        px: 2,
                        py: 0.9,
                        fontSize: 13,
                        color: COLORS.muted,
                        borderBottom: `1px solid ${COLORS.border}`,
                        backgroundColor: isDefault ? COLORS.softGreen : "#FAF8F2",
                        display: "flex",
                        alignItems: "center",
                        gap: 0.75,
                        minHeight: 34,
                      }}
                    >
                      {isDefault ? (
                        <Typography sx={{ fontSize: 13, fontWeight: 700, color: COLORS.green }}>
                          ● Default
                        </Typography>
                      ) : (
                        <Typography sx={{ fontSize: 13 }}>{address.addressType || "Address"}</Typography>
                      )}
                      {isDefault && (
                        <Typography sx={{ fontSize: 13, color: COLORS.muted }}>
                          · {address.addressType || "Address"}
                        </Typography>
                      )}
                    </Box>

                    <Box sx={{ p: 2, flex: 1, fontSize: 14, color: COLORS.text, lineHeight: 1.55 }}>
                      <Typography sx={{ fontWeight: 700, fontSize: 15 }}>{address.fullName}</Typography>
                      <Typography sx={{ fontSize: 14 }}>{address.addressLine}</Typography>
                      {address.landmark && (
                        <Typography sx={{ fontSize: 14 }}>Landmark: {address.landmark}</Typography>
                      )}
                      <Typography sx={{ fontSize: 14 }}>
                        {[address.city, address.state].filter(Boolean).join(", ")} {address.pincode}
                      </Typography>
                      <Typography sx={{ fontSize: 14 }}>India</Typography>
                      {address.phone && (
                        <Typography sx={{ fontSize: 14, mt: 0.5 }}>Phone number: {address.phone}</Typography>
                      )}
                    </Box>

                    <Stack
                      direction="row"
                      divider={<Box sx={{ width: "1px", backgroundColor: COLORS.border }} />}
                      spacing={1.5}
                      sx={{ px: 2, py: 1.5, borderTop: `1px solid ${COLORS.border}` }}
                    >
                      <Button sx={linkBtnSx} onClick={() => setMode(address)}>
                        Edit
                      </Button>
                      <Button sx={{ ...linkBtnSx, color: COLORS.red }} onClick={() => handleDelete(address)}>
                        Remove
                      </Button>
                      {!isDefault && (
                        <Button
                          sx={linkBtnSx}
                          onClick={() => {
                            selectAddress(address.id);
                            flash("Default address changed");
                          }}
                        >
                          Set as Default
                        </Button>
                      )}
                    </Stack>
                  </Paper>
                );
              })}
            </Box>

            {savedAddresses.length === 0 && (
              <Typography sx={{ color: COLORS.muted, mt: 3 }}>
                You haven't saved any address yet. Add one to check out faster.
              </Typography>
            )}

            <Box
              sx={{
                mt: 5,
                display: "grid",
                gap: 2.5,
                gridTemplateColumns: { xs: "1fr", md: "repeat(2, 1fr)" },
                maxWidth: 760,
              }}
            >
              <Stack direction="row" spacing={1.5} alignItems="flex-start">
                <LocalShippingOutlined sx={{ color: COLORS.ink }} />
                <Box>
                  <Typography sx={{ fontWeight: 700, fontSize: 14 }}>Free delivery on every order</Typography>
                  <Typography sx={{ fontSize: 13, color: COLORS.muted }}>
                    Your default address is pre-selected at checkout.
                  </Typography>
                </Box>
              </Stack>
              <Stack direction="row" spacing={1.5} alignItems="flex-start">
                <LockOutlined sx={{ color: COLORS.ink }} />
                <Box>
                  <Typography sx={{ fontWeight: 700, fontSize: 14 }}>Stored on this device</Typography>
                  <Typography sx={{ fontSize: 13, color: COLORS.muted }}>
                    Addresses are saved in your browser, only for your account.
                  </Typography>
                </Box>
              </Stack>
            </Box>
          </>
        )}
      </Container>
    </Box>
  );
}
