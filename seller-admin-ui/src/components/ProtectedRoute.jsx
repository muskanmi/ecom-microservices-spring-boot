import { Navigate, Outlet } from "react-router-dom";

function getRole(token) {
  try {
    const payload = JSON.parse(
      atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")),
    );
    return payload.role;
  } catch {
    return null;
  }
}

function ProtectedRoute() {
  const token = localStorage.getItem("token");

  if (!token) {
    return <Navigate to="/unauthorized" replace />;
  }

  if (getRole(token) !== "SELLER") {
    if (getRole(token) === null) {
      localStorage.removeItem("token");
    }
    return <Navigate to="/unauthorized" replace />;
  }

  return <Outlet />;
}

export default ProtectedRoute;
