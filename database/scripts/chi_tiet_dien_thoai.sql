-- Nội dung mẫu cho trang chi tiết. Tiêu đề bắt đầu bằng "## " trên dòng riêng.
-- https://support.apple.com/vi-vn/125090 và https://support.apple.com/vi-vn/125091
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
START TRANSACTION;
UPDATE sanpham SET MoTa = CONCAT(
 CASE MaModel
 WHEN 'IPH17PM' THEN 'iPhone 17 Pro Max có màn hình 6,9 inch, đủ rộng để xem lại cảnh quay, chỉnh sửa video và đọc tài liệu dài. Tần số quét thích ứng lên đến 120 Hz giúp thao tác cuộn và chuyển cảnh mượt mà.'
 ELSE 'iPhone 17 Pro kết hợp màn hình 6,3 inch với hệ thống ba camera 48 MP. Kích thước gọn hơn bản Pro Max giúp bạn dễ cầm máy khi chụp ảnh hoặc xem bản đồ trên đường đi.'
 END,
 '

## Thiết kế và hệ thống tản nhiệt buồng hơi
Khung nhôm nguyên khối kết hợp với buồng hơi để phân tán nhiệt từ chip ra thân máy. Thiết kế này giúp máy duy trì hiệu năng khi quay video 4K hoặc chơi game trong thời gian dài.

## Hiệu năng xử lý với chip Apple A19 Pro
Chip A19 Pro xử lý các tác vụ như chỉnh sửa ảnh RAW, dựng clip và chạy các tính năng trí tuệ nhân tạo trên thiết bị. Màn hình Super Retina XDR OLED giúp bạn kiểm tra vùng sáng và tối ngay khi chỉnh ảnh.

## Hệ thống camera Pro Fusion 48 MP
Camera chính, góc siêu rộng và tele đều có độ phân giải 48 MP. Bạn có thể dùng góc siêu rộng để lấy trọn khung cảnh, chuyển sang tele 4x để chụp chủ thể ở xa hoặc chọn mức 8x chất lượng quang học ở độ phân giải 12 MP.')
WHERE MaModel IN ('IPH17PM','IPH17P') AND BINARY MoTa=BINARY CONCAT(TenSP,' - smartphone cao cap cua Apple');

UPDATE sanpham SET MoTa = CASE MaModel
 WHEN 'XM15' THEN 'Xiaomi 15 có màn hình AMOLED 6,36 inch, tần số quét 120 Hz và chip Snapdragon 8 Elite.

## Chụp ảnh và quay video
Ba camera sau 50 MP hỗ trợ nhiều tiêu cự để chụp từ phong cảnh đến chân dung. Máy cho phép quay video 8K ở 24 hoặc 30 khung hình mỗi giây.'
 WHEN 'XMI15U' THEN 'Xiaomi 15 Ultra sử dụng màn hình AMOLED 6,73 inch và chip Snapdragon 8 Elite. Tần số quét 120 Hz giúp chuyển động trên màn hình mượt mà khi bạn cuộn trang hoặc xem ảnh.'
 WHEN 'XMI15T' THEN 'Xiaomi 15T trang bị màn hình AMOLED 6,83 inch với tần số quét 120 Hz. Máy sử dụng chip Dimensity 8400-Ultra.'
 END
WHERE (MaModel='XM15' AND BINARY MoTa=BINARY 'Xiaomi 15 - smartphone cao cấp Xiaomi')
 OR (MaModel='XMI15U' AND BINARY MoTa=BINARY 'Xiaomi 15 Ultra - smartphone cao cap Xiaomi')
 OR (MaModel='XMI15T' AND BINARY MoTa=BINARY 'Xiaomi 15T - smartphone Xiaomi');

-- Chuẩn hóa các dòng mẫu không dấu, không thay mô tả đã chỉnh sửa.
UPDATE sanpham s JOIN hang h ON h.MaHang=s.MaHang
SET s.MoTa = CONCAT(s.TenSP, ' là ', CASE
 WHEN s.MoTa LIKE '%smartphone cao cap%' THEN 'điện thoại cao cấp'
 WHEN s.MoTa LIKE '%smartphone tam trung%' THEN 'điện thoại tầm trung'
 WHEN s.MoTa LIKE '%smartphone gaming%' THEN 'điện thoại chơi game'
 WHEN s.MoTa LIKE '%smartphone gap%' THEN 'điện thoại màn hình gập'
 ELSE 'điện thoại thông minh' END, ' của ',h.TenHang,'.')
WHERE BINARY s.MoTa IN (
 BINARY CONCAT(s.TenSP,' - smartphone cao cap ',h.TenHang),
 BINARY CONCAT(s.TenSP,' - smartphone tam trung ',h.TenHang),
 BINARY CONCAT(s.TenSP,' - smartphone ',h.TenHang),
 BINARY CONCAT(s.TenSP,' - smartphone gaming ',h.TenHang),
 BINARY CONCAT(s.TenSP,' - smartphone cao cap ',LOWER(h.TenHang)),
 BINARY CONCAT(s.TenSP,' - smartphone ',LOWER(h.TenHang)),
 BINARY 'iPhone Duo - smartphone gap moi nhat');

-- Không thay thế giá trị thông số đã điền.
CREATE TEMPORARY TABLE detail_specs (
  nhom VARCHAR(100), ten VARCHAR(150), giaTri VARCHAR(255)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
INSERT INTO detail_specs VALUES
 ('Màn hình','Độ phân giải',NULL),
 ('Hệ điều hành & CPU','Hệ điều hành','iOS 26'),
 ('Camera sau','Độ phân giải','Chính 48 MP + Siêu rộng 48 MP + Tele 48 MP (4x)'),
 ('Camera trước','Độ phân giải','18 MP Center Stage, khẩu độ ƒ/1.9'),
 ('Pin & Sạc','Sạc không dây','MagSafe lên đến 25 W'),
 ('Kết nối','Mạng di động','5G'),
 ('Kết nối','Wi-Fi','Wi-Fi 7'),
 ('Kết nối','Bluetooth','Bluetooth 6'),
 ('Kết nối','Cổng kết nối/sạc','USB-C'),
 ('Tiện ích','Kháng nước, bụi','IP68 (độ sâu tối đa 6 m trong 30 phút)');
INSERT INTO thongsokythuat (MaNhom,TenThongSo,ThuTuHienThi)
SELECT n.MaNhom,d.ten,20 FROM detail_specs d JOIN nhomthongso n ON n.TenNhom=d.nhom
WHERE NOT EXISTS (SELECT 1 FROM thongsokythuat t WHERE t.MaNhom=n.MaNhom AND t.TenThongSo=d.ten);
INSERT INTO chitietthongso (MaSP,MaThongSo,GiaTri)
SELECT s.MaSP,t.MaThongSo,COALESCE(d.giaTri,IF(s.MaModel='IPH17PM','2868 × 1320 pixel (460 ppi)','2622 × 1206 pixel (460 ppi)'))
FROM detail_specs d JOIN nhomthongso n ON n.TenNhom=d.nhom
JOIN thongsokythuat t ON t.MaNhom=n.MaNhom AND t.TenThongSo=d.ten
JOIN sanpham s ON s.MaModel IN ('IPH17PM','IPH17P')
WHERE NOT EXISTS(SELECT 1 FROM chitietthongso c WHERE c.MaSP=s.MaSP AND c.MaThongSo=t.MaThongSo);
DROP TEMPORARY TABLE detail_specs;
COMMIT;
