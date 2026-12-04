import { Navigate, Outlet } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

/**
 * RoleBasedRoute
 *
 * Chức năng:
 * - Kiểm tra vai trò người dùng.
 * - Chỉ cho phép những vai trò nằm trong allowedRoles.
 * - Chuyển hướng nếu người dùng không đủ quyền.
 *
 * @param {Array<string>} allowedRoles - Danh sách vai trò được phép.
 */
const RoleBasedRoute = ({ allowedRoles = [] }) => {
  // Lấy thông tin người dùng từ AuthContext.
  const { user } = useAuth();

  // Lấy vai trò hiện tại của người dùng.
  const vaiTro = user?.vaiTro;

  // Nếu không có vai trò hợp lệ, từ chối truy cập.
  if (!vaiTro) {
    return <Navigate to="/" replace />;
  }

  // Kiểm tra vai trò có nằm trong danh sách được phép không.
  const coQuyenTruyCap = allowedRoles.includes(vaiTro);

  // Nếu không có quyền, chuyển về trang chủ.
  if (!coQuyenTruyCap) {
    return <Navigate to="/" replace />;
  }

  // Nếu có quyền, cho phép hiển thị Route con.
  return <Outlet />;
};

export default RoleBasedRoute;
