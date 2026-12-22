import ShoppingBagOutlinedIcon from "@mui/icons-material/ShoppingBagOutlined";
import AssignmentReturnOutlinedIcon from "@mui/icons-material/AssignmentReturnOutlined";
import Inventory2OutlinedIcon from "@mui/icons-material/Inventory2Outlined";

export const TYPE_META = {
  ORDER: {
    label: "Orders",
    Icon: ShoppingBagOutlinedIcon,
    bg: "#E6F1EE",
    color: "#1F4D47",
  },
  RETURN: {
    label: "Returns",
    Icon: AssignmentReturnOutlinedIcon,
    bg: "#FFF1D6",
    color: "#B7791F",
  },
  STOCK: {
    label: "Stock",
    Icon: Inventory2OutlinedIcon,
    bg: "#FDECEC",
    color: "#C0392B",
  },
};

export const timeAgo = (iso) => {
  if (!iso) return "Needs attention";
  const diff = Math.max(0, Date.now() - new Date(iso).getTime());
  const minutes = Math.floor(diff / 60000);
  if (minutes < 1) return "Just now";
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} hr ago`;
  const days = Math.floor(hours / 24);
  if (days < 7) return `${days} day${days > 1 ? "s" : ""} ago`;
  return new Date(iso).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
};

export const dayGroup = (iso) => {
  if (!iso) return "Inventory alerts";
  const date = new Date(iso);
  const today = new Date();
  const startOf = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate());
  const days = Math.round((startOf(today) - startOf(date)) / 86400000);
  if (days <= 0) return "Today";
  if (days === 1) return "Yesterday";
  if (days < 7) return "This week";
  return date.toLocaleDateString("en-IN", { month: "long", year: "numeric" });
};
