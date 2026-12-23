-- Chỉ dùng cho dữ liệu thử nghiệm cục bộ. Không ghi đè giá hoặc tồn kho đã có.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
START TRANSACTION;
CREATE TEMPORARY TABLE pk_demo (
  model VARCHAR(30) PRIMARY KEY, ten VARCHAR(50), mau VARCHAR(20), gia INT, thuTu INT
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
INSERT INTO pk_demo VALUES
 ('MD3J4','Củ sạc Apple USB-C 20W','Trắng',490000,1),
 ('MW493','Cáp sạc USB-C 1m','Trắng',390000,2),
 ('MGFW4','Ốp lưng MagSafe trong suốt','Trong suốt',590000,3);
INSERT INTO mausac(TenMau) SELECT 'Trong suốt' WHERE NOT EXISTS
 (SELECT 1 FROM mausac WHERE TenMau='Trong suốt');
INSERT INTO sanpham(TenSP,MaModel,MaDanhMuc,MaHang,TrangThai,NgayLenKe)
SELECT d.ten,d.model,c.MaDanhMuc,h.MaHang,1,NOW()
FROM pk_demo d JOIN danhmuc c ON c.TenDanhMuc='Phụ kiện' JOIN hang h ON h.TenHang='Apple'
WHERE NOT EXISTS (SELECT 1 FROM sanpham s WHERE s.MaModel=d.model);
INSERT INTO phienban(SKU,MaSP,MaCHDL,MaMauSac,MaThiTruong,NoiBat)
SELECT CONCAT('TV-PK-',d.model),s.MaSP,NULL,m.MaMauSac,t.MaThiTruong,0
FROM pk_demo d JOIN sanpham s ON s.MaModel=d.model AND s.TenSP=d.ten
JOIN mausac m ON m.TenMau=d.mau JOIN thitruong t ON t.MaCode='VN'
WHERE NOT EXISTS (SELECT 1 FROM phienban p WHERE p.SKU=CONCAT('TV-PK-',d.model));
CREATE TEMPORARY TABLE pk_rows AS
SELECT p.MaPB,d.* FROM pk_demo d JOIN phienban p ON p.SKU=CONCAT('TV-PK-',d.model)
JOIN sanpham s ON s.MaSP=p.MaSP AND s.MaModel=d.model AND s.TenSP=d.ten;
INSERT INTO lichsugia(MaPB,Gia,NgayBatDau)
SELECT MaPB,gia,NOW() FROM pk_rows r WHERE NOT EXISTS (SELECT 1 FROM lichsugia l WHERE l.MaPB=r.MaPB);
INSERT INTO anh(MaPB,DuongDanAnh,ThuTuHienThi)
SELECT MaPB,CONCAT('/images/products/apple/accessories/',model,'.jpg'),1 FROM pk_rows r
WHERE NOT EXISTS (SELECT 1 FROM anh a WHERE a.MaPB=r.MaPB);
INSERT INTO tonkho(MaKho,MaPB,SoLuongTon)
SELECT k.MaKho,r.MaPB,10 FROM pk_rows r JOIN kho k ON k.MaKho=1 AND k.TenKho='Kho Ha Noi'
WHERE NOT EXISTS (SELECT 1 FROM tonkho tk WHERE tk.MaKho=k.MaKho AND tk.MaPB=r.MaPB);
INSERT INTO phukienmuakem(MaSP,MaPB,ThuTu)
SELECT s.MaSP,r.MaPB,r.thuTu FROM pk_rows r JOIN sanpham s ON s.MaModel='IPH17PM'
WHERE NOT EXISTS (SELECT 1 FROM phukienmuakem pk WHERE pk.MaSP=s.MaSP AND pk.MaPB=r.MaPB);
DROP TEMPORARY TABLE pk_demo, pk_rows;
COMMIT;
