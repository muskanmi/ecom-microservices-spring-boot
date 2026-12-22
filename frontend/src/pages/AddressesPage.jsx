import {
  Box,
  Button,
  Chip,
  Container,
  IconButton,
  Paper,
  Stack,
  Typography,
} from "@mui/material";
import {
  AddRounded,
  DeleteOutlined,
  EditOutlined,
  HomeOutlined,
  PlaceOutlined,
  WorkOutlineOutlined,
  CheckCircleRounded,
} from "@mui/icons-material";
import { useOutletContext } from "react-router-dom";

const COLORS = {
  ink: "#173F3D",
  gold: "#E8AA2B",
  goldDark: "#D59418",
  paper: "#FFFCF5",
  border: "#E5DDD0",
  muted: "#756F64",
  softGreen: "#E9F6EF",
  green: "#16824A",
  red: "#C83D3D",
  softRed: "#FFF0F0",
};

const TYPE_ICON = { Home: HomeOutlined, Work: WorkOutlineOutlined };

export default function AddressesPage() {
  const { addresses } = useOutletContext();
  const {
    savedAddresses,
    selectedAddressId,
    addAddress,
    editAddress,
    deleteAddress,
    selectAddress,
  } = addresses;

  const handleDelete = (address) => {
    if (window.confirm("Delete this address?")) {
      deleteAddress(address.id);
    }
  };

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, md: 5 } }}>
      <Stack
        direction={{ xs: "column", sm: "row" }}
        justifyContent="space-between"
        alignItems={{ xs: "flex-start", sm: "flex-end" }}
        spacing={2}
        sx={{ mb: 4 }}
      >
        <Box>
          <Typography
            sx={{
              fontSize: 12,
              letterSpacing: "0.18em",
              color: COLORS.muted,
              fontWeight: 700,
            }}
          >
            MARKETPLACE · YOUR ACCOUNT
          </Typography>
          <Typography
            component="h1"
            sx={{ fontSize: { xs: 30, md: 40 }, fontWeight: 800, color: COLORS.ink }}
          >
            Your Addresses
          </Typography>
          <Typography sx={{ color: COLORS.muted, mt: 0.5 }}>
            Choose where your orders are delivered. The default address is used
            at checkout.
          </Typography>
        </Box>

        <Button
          variant="contained"
          startIcon={<AddRounded />}
          onClick={addAddress}
          sx={{
            px: 2.5,
            py: 1.1,
            borderRadius: 2,
            textTransform: "none",
            fontWeight: 700,
            backgroundColor: COLORS.ink,
            color: "#FFFFFF",
            boxShadow: "none",
            "&:hover": { backgroundColor: "#103331", boxShadow: "none" },
          }}
        >
          Add new address
        </Button>
      </Stack>

      {savedAddresses.length === 0 ? (
        <Paper
          elevation={0}
          sx={{
            p: { xs: 4, md: 8 },
            textAlign: "center",
            borderRadius: 4,
            border: `1px dashed ${COLORS.border}`,
            backgroundColor: COLORS.paper,
          }}
        >
          <Box
            sx={{
              width: 72,
              height: 72,
              mx: "auto",
              mb: 2,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              borderRadius: "50%",
              backgroundColor: COLORS.softGreen,
              color: COLORS.ink,
            }}
          >
            <PlaceOutlined sx={{ fontSize: 36 }} />
          </Box>
          <Typography sx={{ fontSize: 20, fontWeight: 800, color: COLORS.ink }}>
            No saved addresses yet
          </Typography>
          <Typography sx={{ color: COLORS.muted, mt: 0.5, mb: 3 }}>
            Add an address once and use it for every order.
          </Typography>
          <Button
            variant="contained"
            startIcon={<AddRounded />}
            onClick={addAddress}
            sx={{
              textTransform: "none",
              fontWeight: 700,
              borderRadius: 2,
              backgroundColor: COLORS.gold,
              color: "#2C271F",
              boxShadow: "none",
              "&:hover": { backgroundColor: COLORS.goldDark, boxShadow: "none" },
            }}
          >
            Add your first address
          </Button>
        </Paper>
      ) : (
        <Box
          sx={{
            display: "grid",
            gap: 2.5,
            gridTemplateColumns: { xs: "1fr", md: "repeat(2, 1fr)" },
          }}
        >
          {savedAddresses.map((address) => {
            const isDefault = String(selectedAddressId) === String(address.id);
            const Icon = TYPE_ICON[address.addressType] || PlaceOutlined;

            return (
              <Paper
                key={address.id}
                elevation={0}
                sx={{
                  p: 3,
                  borderRadius: 3,
                  backgroundColor: COLORS.paper,
                  border: `2px solid ${isDefault ? COLORS.ink : COLORS.border}`,
                  display: "flex",
                  flexDirection: "column",
                  gap: 1.5,
                }}
              >
                <Stack direction="row" justifyContent="space-between" alignItems="center">
                  <Stack direction="row" spacing={1} alignItems="center">
                    <Icon sx={{ color: COLORS.ink }} />
                    <Typography sx={{ fontWeight: 800, color: COLORS.ink }}>
                      {address.addressType || "Address"}
                    </Typography>
                    {isDefault && (
                      <Chip
                        size="small"
                        icon={<CheckCircleRounded />}
                        label="Default"
                        sx={{
                          fontWeight: 700,
                          color: COLORS.green,
                          backgroundColor: COLORS.softGreen,
                          "& .MuiChip-icon": { color: COLORS.green },
                        }}
                      />
                    )}
                  </Stack>

                  <Box>
                    <IconButton
                      aria-label="Edit address"
                      onClick={() => editAddress(address)}
                      sx={{ color: COLORS.ink }}
                    >
                      <EditOutlined />
                    </IconButton>
                    <IconButton
                      aria-label="Delete address"
                      onClick={() => handleDelete(address)}
                      sx={{ color: COLORS.red }}
                    >
                      <DeleteOutlined />
                    </IconButton>
                  </Box>
                </Stack>

                <Box>
                  <Typography sx={{ fontWeight: 700, color: "#27231E" }}>
                    {address.fullName}
                  </Typography>
                  <Typography sx={{ color: COLORS.muted, mt: 0.5 }}>
                    {address.addressLine}
                    {address.landmark ? `, ${address.landmark}` : ""}
                  </Typography>
                  <Typography sx={{ color: COLORS.muted }}>
                    {[address.city, address.state, address.pincode]
                      .filter(Boolean)
                      .join(", ")}
                  </Typography>
                  {address.phone && (
                    <Typography sx={{ color: COLORS.muted, mt: 0.5 }}>
                      Phone: {address.phone}
                    </Typography>
                  )}
                </Box>

                {!isDefault && (
                  <Button
                    variant="outlined"
                    onClick={() => selectAddress(address.id)}
                    sx={{
                      alignSelf: "flex-start",
                      textTransform: "none",
                      fontWeight: 700,
                      borderRadius: 2,
                      color: COLORS.ink,
                      borderColor: COLORS.ink,
                      "&:hover": {
                        borderColor: COLORS.ink,
                        backgroundColor: COLORS.softGreen,
                      },
                    }}
                  >
                    Set as default
                  </Button>
                )}
              </Paper>
            );
          })}
        </Box>
      )}
    </Container>
  );
}
