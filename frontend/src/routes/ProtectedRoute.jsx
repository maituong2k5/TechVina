import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

/**
 * ProtectedRoute
 *
 * Chức năng:
 * - Kiểm tra trạng thái đăng nhập.
 * - Chờ Cognito kiểm tra phiên đăng nhập.
 * - Nếu chưa đăng nhập, chuyển đến trang Login.
 * - Nếu đã đăng nhập, cho phép truy cập trang con.
 */
const ProtectedRoute = () => {
  // Lấy trạng thái xác thực từ AuthContext.
  const { isAuthenticated, isLoading } = useAuth();

  // Lưu lại URL người dùng đang muốn truy cập.
  const location = useLocation();

  // Bước 1: Chờ Cognito hoàn tất kiểm tra phiên đăng nhập.
  if (isLoading) {
    return <div>Đang kiểm tra đăng nhập...</div>;
  }

  // Bước 2: Nếu chưa đăng nhập, chuyển đến trang Login.
  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  // Bước 3: Đã đăng nhập, cho phép hiển thị trang con.
  return <Outlet />;
};

export default ProtectedRoute;
