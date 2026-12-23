# Ngày lên kệ sản phẩm

Admin và Staff sử dụng Bearer token. Áp dụng migration V3 nếu cơ sở dữ liệu chưa có cột `sanpham.NgayLenKe`. Mỗi sản phẩm có một ngày lên kệ dùng chung cho các phiên bản.

## Đặt và đổi lịch

Gọi `PATCH /api/nhan-vien/products/21/release-date` với `Content-Type: application/json`. Thay 21 bằng mã sản phẩm cần sửa.

```json
{"ngayLenKe":"2026-12-25T09:30:00"}
```

Dùng giờ địa phương của máy chủ backend, theo định dạng `yyyy-MM-ddTHH:mm` hoặc `yyyy-MM-ddTHH:mm:ss`, không kèm Z hay độ lệch múi giờ. Có thể gửi trực tiếp giá trị từ input datetime-local. Cấu hình máy chủ theo giờ Việt Nam nếu cửa hàng dùng múi giờ này.

Gỡ lịch bằng cùng API với nội dung sau.

```json
{"ngayLenKe":null}
```

Khi thành công, API trả 200 và thông tin sản phẩm. Thiếu khóa ngayLenKe trong PATCH, ngày sai hoặc chuỗi rỗng trả 400. Mã sản phẩm không tồn tại trả 404.

## Tích hợp biểu mẫu sản phẩm

- POST /api/nhan-vien/products nhận ngayLenKe tùy chọn, mặc định null.
- PUT /api/nhan-vien/products/{id} giữ lịch cũ nếu bỏ qua trường, xóa lịch nếu gửi null.
- GET /api/nhan-vien/products và GET /api/nhan-vien/products/{id} trả ngayLenKe với độ chính xác đến giây.

## Hiển thị trang chủ

GET /api/san-pham/moi xét các sản phẩm đủ điều kiện có ngày lên kệ không muộn hơn giờ máy chủ tại thời điểm truy vấn. Ngày gần nhất xếp trước. Tải lại danh sách để nhận thay đổi. Ngày lên kệ không điều khiển trạng thái bán hàng, tìm kiếm, chi tiết hay các mục khác.
