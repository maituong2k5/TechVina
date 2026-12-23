-- Giữ nguyên loại giảm FIXED/PERCENT và các chương trình hiện tại.
ALTER TABLE giamgia ADD COLUMN FlashSale TINYINT(1) NOT NULL DEFAULT 0;
