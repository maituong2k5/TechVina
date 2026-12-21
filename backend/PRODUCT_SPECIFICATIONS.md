# Quản lý thông số sản phẩm

Admin và Staff dùng Bearer token. Thông số gắn với mã sản phẩm `maSP`, dùng chung cho các phiên bản. Không thay đổi RAM, ROM, màu hoặc tồn kho của từng SKU khi lưu thông số.

## Tải biểu mẫu

`GET /api/nhan-vien/products/21/specifications` trả về các nhóm và thông số theo thứ tự hiển thị. Ví dụ một phần phản hồi

```json
[
  {
    "maNhom": 1,
    "tenNhom": "Màn hình",
    "danhSachThongSo": [
      {"maThongSo": 8, "tenThongSo": "Tần số quét", "donVi": "Hz", "giaTri": null}
    ]
  }
]
```

Dùng mã từ phản hồi trên máy đang chạy. Tên có thể trùng giữa các nhóm, ví dụ độ phân giải camera trước và sau. Giá trị chưa nhập là null. Hiển thị đơn vị bên cạnh ô nhập.

## Lưu giá trị

Gửi JSON với Content-Type application/json. Hai thao tác lưu trả HTTP 200 và biểu mẫu cập nhật.

- `PUT /api/nhan-vien/products/21/specifications/8` thêm hoặc sửa một giá trị với nội dung `{"giaTri":"120"}`.
- `PATCH /api/nhan-vien/products/21/specifications` chỉ cập nhật những mục được gửi, tối đa 200 mục mỗi lần. Ví dụ

```json
{
  "thongSo": [
    {"maThongSo": 5, "giaTri": "OLED"},
    {"maThongSo": 8, "giaTri": "120"},
    {"maThongSo": 9, "giaTri": "A19 Pro"}
  ]
}
```

Nếu một mục sai, toàn bộ lần lưu bị hủy. Giá trị dạng chuỗi, bỏ khoảng trắng hai đầu, tối đa 65.535 byte UTF-8. Mã lặp, giá trị trống và danh sách trống trả 400. Sản phẩm hoặc thông số không tồn tại trả 404.

## Xóa và kiểm tra kết quả

`DELETE /api/nhan-vien/products/21/specifications/8` xóa giá trị của riêng sản phẩm 21, trả 204. Nếu chưa có giá trị thì trả 404. Định nghĩa thông số và giá trị của sản phẩm khác vẫn được giữ.

`GET /api/thong-so-ky-thuat/21` là API công khai hiện có, chỉ trả các mục đã nhập. Trang chủ dùng tên Công nghệ màn hình, Kích thước màn hình, Tần số quét và Chip xử lý (CPU). Tải lại dữ liệu sau khi lưu.
