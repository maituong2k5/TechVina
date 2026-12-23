-- Local catalog seed. Does not create warehouse balances or promotions.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
START TRANSACTION;

INSERT INTO cauhinhdungluong (MaRam, MaRom)
SELECT r.MaRam, d.MaRom FROM ram r CROSS JOIN rom d
WHERE r.DungLuong=12 AND d.DungLuong IN (256,512,1024)
AND NOT EXISTS (SELECT 1 FROM cauhinhdungluong c WHERE c.MaRam=r.MaRam AND c.MaRom=d.MaRom);

CREATE TEMPORARY TABLE tv17_variants AS
SELECT s.MaSP,c.MaCHDL,m.MaMauSac,t.MaThiTruong,d.DungLuong,
       CASE m.TenMau WHEN 'Cam vũ trụ' THEN 'orange' WHEN 'Xanh đậm' THEN 'blue' ELSE 'silver' END AS color,
       CASE d.DungLuong WHEN 256 THEN 34990000 WHEN 512 THEN 40990000 ELSE 46990000 END AS price
FROM sanpham s
JOIN thitruong t ON t.MaCode='VN'
JOIN mausac m ON m.TenMau IN ('Cam vũ trụ','Xanh đậm','Bạc')
JOIN ram r ON r.DungLuong=12
JOIN cauhinhdungluong c ON c.MaRam=r.MaRam
JOIN rom d ON d.MaRom=c.MaRom AND d.DungLuong IN (256,512,1024)
WHERE s.MaModel='IPH17PM' AND s.TenSP='iPhone 17 Pro Max';

INSERT INTO phienban (SKU,MaSP,MaCHDL,MaMauSac,MaThiTruong,NoiBat)
SELECT CONCAT('IPH17PM-12-',v.DungLuong,'-',UPPER(v.color),'-VN'),
       v.MaSP,v.MaCHDL,v.MaMauSac,v.MaThiTruong,0
FROM tv17_variants v LEFT JOIN phienban p USING (MaSP,MaCHDL,MaMauSac,MaThiTruong)
WHERE p.MaPB IS NULL ORDER BY v.DungLuong,FIELD(v.color,'orange','blue','silver');

INSERT INTO lichsugia (MaPB,Gia,NgayBatDau)
SELECT p.MaPB,v.price,NOW() FROM tv17_variants v
JOIN phienban p USING (MaSP,MaCHDL,MaMauSac,MaThiTruong)
WHERE NOT EXISTS (SELECT 1 FROM lichsugia l WHERE l.MaPB=p.MaPB);

SET @folder='/images/products/apple/iphone-17-prm/';
-- Upgrade only the original low-resolution catalog cover, keeping its ID.
UPDATE anh a JOIN phienban p ON a.MaPB=p.MaPB
JOIN tv17_variants v ON p.MaSP=v.MaSP AND p.MaCHDL=v.MaCHDL
 AND p.MaMauSac=v.MaMauSac AND p.MaThiTruong=v.MaThiTruong
SET a.DuongDanAnh=CONCAT(@folder,'orange-pair.jpg')
WHERE v.color='orange' AND a.ThuTuHienThi=1
AND a.DuongDanAnh=CONCAT(@folder,'iphone-17-pro-max-cosmic-orange-pdp-image-position-1-cosmic-orange-color-vn-vi.webp');

INSERT INTO anh (MaPB,DuongDanAnh,ThuTuHienThi)
SELECT p.MaPB,CONCAT(@folder,v.color,'-',f.angle,'.jpg'),f.pos
FROM tv17_variants v JOIN phienban p USING (MaSP,MaCHDL,MaMauSac,MaThiTruong)
CROSS JOIN (SELECT 1 pos,'pair' angle UNION ALL SELECT 2,'camera'
            UNION ALL SELECT 3,'side' UNION ALL SELECT 4,'front') f
WHERE NOT EXISTS (SELECT 1 FROM anh a WHERE a.MaPB=p.MaPB AND
 (a.ThuTuHienThi=f.pos OR a.DuongDanAnh=CONCAT(@folder,v.color,'-',f.angle,'.jpg')));

-- Full back and side views from Mozillion. Only replace the original demo close-ups.
UPDATE anh a JOIN phienban p ON p.MaPB=a.MaPB
JOIN sanpham s ON s.MaSP=p.MaSP
JOIN mausac m ON m.MaMauSac=p.MaMauSac
JOIN thitruong t ON t.MaThiTruong=p.MaThiTruong
JOIN (SELECT 'Cam vũ trụ' AS label,'orange' AS prefix
      UNION ALL SELECT 'Xanh đậm','blue' UNION ALL SELECT 'Bạc','silver') colors
 ON colors.label=m.TenMau
SET a.DuongDanAnh=CONCAT(@folder,colors.prefix,
 IF(a.ThuTuHienThi=2,'-back.png','-side.png'))
WHERE s.MaModel='IPH17PM' AND t.MaCode='VN'
AND ((a.ThuTuHienThi=2 AND a.DuongDanAnh=CONCAT(@folder,colors.prefix,'-camera.jpg'))
 OR (a.ThuTuHienThi=3 AND a.DuongDanAnh=CONCAT(@folder,colors.prefix,'-side.jpg')));

DROP TEMPORARY TABLE tv17_variants;
COMMIT;