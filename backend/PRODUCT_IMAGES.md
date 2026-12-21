# Ảnh sản phẩm TechVina

Dùng mã phiên bản `maPB` để tách ảnh theo màu và cấu hình. Dùng token Bearer của ADMIN hoặc STAFF cho các thao tác ghi. Các đường dẫn dưới đây tính từ gốc backend.

| Phương thức | Đường dẫn | Dữ liệu và kết quả |
|---|---|---|
| GET | /api/phien-ban/{maPB}/anh | Công khai, trả danh sách theo thứ tự tăng dần |
| POST | /api/nhan-vien/variants/{maPB}/images | multipart/form-data, lặp khóa files cho mỗi ảnh. Trả 201 cùng toàn bộ danh sách |
| PATCH | /api/nhan-vien/variants/{maPB}/images/{maAnh}/cover | Đưa ảnh lên đầu, trả danh sách mới |
| PUT | /api/nhan-vien/variants/{maPB}/images/order | JSON là mảng đầy đủ mã ảnh, ví dụ [18,16,17]. Trả danh sách mới |
| DELETE | /api/nhan-vien/variants/{maPB}/images/{maAnh} | Trả 204. Ảnh kế tiếp lên đầu nếu xóa ảnh đại diện |
| GET | /api/product-images/{name} | Công khai, trả tệp JPEG hoặc PNG |

Mỗi phần tử có `maAnh`, `duongDanAnh`, `thuTuHienThi`. Ảnh đầu tiên là ảnh đại diện. Tải thêm sẽ nối vào cuối danh sách. Nếu hai người cùng chỉnh và danh sách mã ảnh thay đổi, hãy tải lại trước khi sắp xếp.

## Ví dụ cho giao diện Admin

```js
async function uploadImages(apiBase, maPB, files, token) {
  const body = new FormData();
  for (const file of files) body.append("files", file);
  const response = await fetch(
    apiBase + "/api/nhan-vien/variants/" + maPB + "/images",
    { method: "POST", headers: { Authorization: "Bearer " + token }, body }
  );
  if (!response.ok) throw new Error(await response.text());
  return response.json();
}
```

Để trình duyệt tự đặt Content-Type và boundary. Chọn 1–5 tệp JPEG, PNG hoặc WebP mỗi lần, tối đa 5 MiB mỗi tệp, 6000 px mỗi chiều và 12 triệu điểm ảnh. Backend đọc khung hình đầu tiên và mã hóa lại, giữ độ trong suốt bằng PNG. Khi một ảnh bị từ chối, giao dịch bị hủy cho cả lô.

## Lưu trữ

Mặc định dùng `~/.techvina/product-images` của tài khoản chạy Java. Đặt `PRODUCT_IMAGE_DIR` để đổi thư mục. Khi triển khai container, gắn ổ lưu trữ bền vững, chia sẻ giữa các instance và sao lưu cùng MySQL. Giữ tuyến /api/ chuyển tiếp đến backend như Vite local. Ảnh cũ trong /images/ vẫn do frontend phục vụ. Xóa bản ghi ảnh cũ không xóa tệp của frontend.

Không cần migration. Khi chuyển máy, đồng bộ tệp ảnh riêng với dữ liệu bảng anh. Không đưa token hoặc ảnh tải lên vào Git.
