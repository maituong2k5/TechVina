
-- Cho phép QuanHuyen nhận NULL đối với địa chỉ sau sáp nhập.
ALTER TABLE donhang
MODIFY COLUMN QuanHuyen VARCHAR(100) NULL;
