// Chỉ chuyển về các trang nội bộ cần đăng nhập. Quyền truy cập do ProtectedRoute
// và API kiểm tra riêng sau khi Cognito trả về thông tin người dùng.
const destinations = [
  /^\/account(?:\/(?:addresses|warranty|security))?$/,
  /^\/my-orders(?:\/\d+)?$/,
  /^\/checkout$/,
  /^\/order-success(?:\/\d+)?$/,
  /^\/thanh-toan\/\d+$/,
  /^\/staff(?:\/(?:products|orders|chuyen-khoan|warranty))?$/,
  /^\/admin$/,
];

export function loginDestination(from) {
  if (typeof from?.pathname !== "string") return "/";
  const path = from.pathname.replace(/\/$/, "");
  if (!destinations.some((rule) => rule.test(path))) return "/";
  // Giữ bộ lọc khi phiên hết hạn trong lúc khách xem danh sách đơn.
  const search = from.search?.startsWith("?") ? from.search : "";
  const hash = from.hash === "#history" ? from.hash : "";
  return path + search + hash;
}
