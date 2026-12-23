-- NULL khi chưa xác định ngày lên kệ. Không gán ngày chạy migration cho sản phẩm cũ.
ALTER TABLE sanpham ADD COLUMN NgayLenKe DATETIME NULL DEFAULT NULL;
