-- Chỉ đọc. Chạy trong MySQL Workbench với schema phone_store.
USE phone_store;

SHOW COLUMNS FROM sanpham LIKE 'NgayLenKe';

SELECT sp.MaSP, sp.TenSP, sp.TrangThai, pb.MaPB, pb.SKU, pb.NoiBat,
       (SELECT a.DuongDanAnh FROM anh a WHERE a.MaPB = pb.MaPB
        ORDER BY a.ThuTuHienThi, a.MaAnh LIMIT 1) AS AnhDaiDien,
       (SELECT g.Gia FROM lichsugia g WHERE g.MaPB = pb.MaPB
        AND g.NgayKetThuc IS NULL AND g.NgayBatDau <= NOW()
        ORDER BY g.NgayBatDau DESC, g.MaLSG DESC LIMIT 1) AS GiaHienTai,
       COALESCE((SELECT SUM(t.SoLuongTon) FROM tonkho t WHERE t.MaPB = pb.MaPB),0) AS TonKho,
       ts.ManHinh, ts.KichThuoc, ts.TanSoQuet, ts.Chip
FROM sanpham sp
JOIN danhmuc dm ON dm.MaDanhMuc = sp.MaDanhMuc
LEFT JOIN phienban pb ON pb.MaSP = sp.MaSP
LEFT JOIN (
    SELECT ct.MaSP,
           MAX(CASE WHEN k.TenThongSo = 'Công nghệ màn hình' THEN ct.GiaTri END) AS ManHinh,
           MAX(CASE WHEN k.TenThongSo = 'Kích thước màn hình' THEN ct.GiaTri END) AS KichThuoc,
           MAX(CASE WHEN k.TenThongSo = 'Tần số quét' THEN ct.GiaTri END) AS TanSoQuet,
           MAX(CASE WHEN k.TenThongSo = 'Chip xử lý (CPU)' THEN ct.GiaTri END) AS Chip
    FROM chitietthongso ct JOIN thongsokythuat k ON k.MaThongSo = ct.MaThongSo
    GROUP BY ct.MaSP
) ts ON ts.MaSP = sp.MaSP
WHERE dm.TenDanhMuc = 'Điện thoại'
ORDER BY sp.MaSP, pb.MaPB;