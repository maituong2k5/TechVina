import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import RoleBasedRoute from "./RoleBasedRoute";

// Chờ khôi phục phiên trước khi chuyển hướng để F5 không làm mất trang đang xem.
// Quyền trên giao diện chỉ điều khiển điều hướng. API vẫn phải kiểm tra từng yêu cầu.
export default function ProtectedRoute({ roles }) {
  const { isAuthenticated, isLoading } = useAuth();
  const location = useLocation();
  if (isLoading) return <div role="status">Đang kiểm tra đăng nhập…</div>;
  if (!isAuthenticated)
    return <Navigate to="/login" state={{ from: location }} replace />;
  return roles ? <RoleBasedRoute allowedRoles={roles} /> : <Outlet />;
}
