export const PAGE_SIZE = 3;
export const tabs = [
  "Tất cả",
  "Chờ xác nhận",
  "Đang xử lý",
  "Đang giao",
  "Đã giao",
  "Đã hủy",
];
// Hai trạng thái nội bộ cùng nằm trong thẻ Đang xử lý của khách hàng.
export const group = (status) =>
  ["Đã xác nhận", "Đang chuẩn bị"].includes(status) ? 2 : tabs.indexOf(status);
const normalize = (value) =>
  value
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .replace(/[\s#-]/g, "");

// Cho phép tìm không dấu và bỏ ký tự # khi dán mã đơn từ trang chi tiết.
export function filterOrders(orders, { tab, days, search }, now = Date.now()) {
  const term = normalize(search);
  return orders.filter(
    (order) =>
      (!tab || group(order.trangThaiDonHang) === tab) &&
      (!days || new Date(order.ngayDat) >= now - days * 86400000) &&
      (!term ||
        normalize(String(order.maDH)).includes(term) ||
        order.danhSachSanPham.some((item) =>
          normalize(item.tenSanPham).includes(term),
        )),
  );
}
