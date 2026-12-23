-- Chỉ thêm dữ liệu còn thiếu. Tần số là mức tối đa, tùy ứng dụng.
-- GP-P8P, OP-R16 và XMI17T dùng ảnh tổng quan do tên màu kho khác hãng.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE TEMPORARY TABLE catalog_seed (
 model VARCHAR(50) PRIMARY KEY, color_name VARCHAR(20), inches VARCHAR(10),
 panel VARCHAR(40), hz VARCHAR(10), cpu VARCHAR(80), photo VARCHAR(100)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- https://www.apple.com/iphone-duo/specs/ (màn hình chính)
-- https://www.oppo.com/en/smartphones/series-reno/reno16/specs/
INSERT INTO catalog_seed VALUES
('IPD',NULL,'7.6','OLED','120','Apple A20 Pro',NULL),
('AS-ROG','Đen','6.0','AMOLED','90','Snapdragon 845','asus-rog-phone.jpg'),
('AS-ZF9','Xanh','5.9','AMOLED','120','Snapdragon 8+ Gen 1','asus-zenfone-9.jpg'),
('GP-P8P','Xám','6.7','OLED','120','Google Tensor G3','google-pixel-8-pro.jpg'),
('GP-P8','Đen','6.2','OLED','120','Google Tensor G3','google-pixel-8.jpg'),
('OP11','Đen','6.7','AMOLED','120','Snapdragon 8 Gen 2','oneplus-11.jpg'),
('OP12','Xanh lá','6.82','AMOLED','120','Snapdragon 8 Gen 3','oneplus-12.png'),
('OP-R16P','Đen','6.32','AMOLED','144','Dimensity 8550 SUPER','oppo-reno16-pro.jpg'),
('OP-R16','Hồng','6.32','AMOLED','120','Snapdragon 7 Gen 4','oppo-reno16.png'),
('RM16','Trắng','6.57','AMOLED','120','Dimensity 6400 Turbo','realme-16.jpg'),
('RM16T','Xanh','6.8','LCD','144','Dimensity 6300','realme-16t.webp'),
('SM-A576','Xanh','6.7','Super AMOLED','120','Exynos 1680','samsung-galaxy-a57.jpg'),
('SM-S948','Đen','6.9','Dynamic AMOLED 2X','120','Snapdragon 8 Elite Gen 5 for Galaxy','samsung-galaxy-s26-ultra.jpg'),
('SONY-X1V','Xanh lá','6.5','OLED','120','Snapdragon 8 Gen 2','sony-xperia-1-v.jpg'),
('SONY-X1','Đen','6.5','OLED','60','Snapdragon 855','sony-xperia-1.jpg'),
('VIVO-V70FE','Xanh','6.83','AMOLED','120','Dimensity 7360-Turbo','vivo-v70-fe.jpg'),
('VIVO-X300P','Đen','6.78','AMOLED','120','Dimensity 9500','vivo-x300-pro.jpg'),
('XMI17','Đen','6.3','AMOLED','120','Snapdragon 8 Elite Gen 5','xiaomi-17.jpg'),
('XMI17T','Xám','6.59','AMOLED','120','Dimensity 8500-Ultra','xiaomi-17t.png');

START TRANSACTION;
INSERT INTO chitietthongso (MaSP, MaThongSo, GiaTri)
SELECT s.MaSP, t.MaThongSo, CASE t.TenThongSo
 WHEN 'Kích thước màn hình' THEN CONCAT(d.inches,' inch')
 WHEN 'Công nghệ màn hình' THEN d.panel
 WHEN 'Tần số quét' THEN CONCAT(d.hz,' Hz')
 WHEN 'Chip xử lý (CPU)' THEN d.cpu END
FROM catalog_seed d JOIN sanpham s ON s.MaModel=d.model
JOIN thongsokythuat t ON t.TenThongSo IN ('Kích thước màn hình','Công nghệ màn hình','Tần số quét','Chip xử lý (CPU)')
LEFT JOIN chitietthongso c ON c.MaSP=s.MaSP AND c.MaThongSo=t.MaThongSo
WHERE c.MaCTTS IS NULL;
SELECT ROW_COUNT() AS added_specs;

INSERT INTO anh (MaPB, DuongDanAnh, ThuTuHienThi)
SELECT p.MaPB, CONCAT('/images/products/catalog/',d.photo), 1
FROM catalog_seed d JOIN sanpham s ON s.MaModel=d.model
JOIN phienban p ON p.MaSP=s.MaSP
JOIN mausac m ON m.MaMauSac=p.MaMauSac AND m.TenMau=d.color_name
LEFT JOIN anh a ON a.MaPB=p.MaPB
WHERE a.MaAnh IS NULL;
SELECT ROW_COUNT() AS added_images;
COMMIT;
DROP TEMPORARY TABLE catalog_seed;

-- Nguồn ảnh
-- asus-rog-phone.jpg https://storeimages.kickmobiles.com/ebayimages/asus/rog/bk/1.jpg
-- asus-zenfone-9.jpg https://img1.kakaku.k-img.com/images/productimage/fullscale/K0001477792.jpg
-- google-pixel-8-pro.jpg https://fonezone.com/cdn/shop/files/jakls.jpg?v=1757421465
-- google-pixel-8.jpg https://m.media-amazon.com/images/I/61w-WaWnDZL._AC_SL1280_.jpg
-- oneplus-11.jpg https://www.vopmart.com/media/catalog/product/cache/ee14c5ab36c97d39d331f867fa3bee63/o/n/oneplus-11-b.jpg
-- oneplus-12.png https://i.hinnavaatlus.ee/p/1200/ec/93/oneplus-12-flowy-emerald11c.png
-- oppo-reno16-pro.jpg https://www.overseaselectronics.com/images/stories/virtuemart/product/OppoReno16Problack2.jpg
-- oppo-reno16.png https://opsg-img-cdn-gl.heytapimg.com/epb/202607/02/5XWmaqCOalQUqhFh.png
-- realme-16.jpg https://vsprod.vijaysales.com/media/catalog/product/a/i/air_white_1_.jpg
-- realme-16t.webp https://cdn.rabimobile.com/1780743618542-rabi_9538.webp
-- samsung-galaxy-a57.jpg https://static01.galaxus.com/productimages/2/1/2/3/1/9/4/9/0/0/6/5/9/6/1/8/6/5/3/019d00c1-acfa-7f60-957e-ae480f2a743c_sea.jpeg
-- samsung-galaxy-s26-ultra.jpg https://shop.greengadgets.net.au/cdn/shop/files/SAMS948B256BLKD.jpg?v=1772692255
-- sony-xperia-1-v.jpg https://dpc8tamkiuhgi.cloudfront.net/ec_media_images/0678580-01.jpg
-- sony-xperia-1.jpg https://r.r10s.jp/ran/img/1001/0004/549/046/087/058/10010004549046087058_1.jpg
-- vivo-v70-fe.jpg https://cdn.myshoptet.com/usr/www.mobilcentrumxxl.cz/user/shop/big/787_vivo-v70-fe-ocean-blue.jpg?ff=1&q=85&sg=38cb01fe&ts=69d87fdf&x=1024&y=1024
-- vivo-x300-pro.jpg https://img.yec.tw/zp/MerchandiseImages/519754B01A-SP-21309041.jpg
-- xiaomi-17.jpg https://www.mobilnisvet.net/images/products/big/478590.jpg
-- xiaomi-17t.png https://storage.irshad.az/products/resized/qTvIqeWlP1Op2DB9fAyMUg7jRj71guKekTWRtMgi.png