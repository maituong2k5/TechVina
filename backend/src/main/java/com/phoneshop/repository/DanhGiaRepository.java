package com.phoneshop.repository;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.phoneshop.dto.ThongKeDanhGiaDTO;

@Repository
public class DanhGiaRepository {
    private final JdbcTemplate jdbc;

    public DanhGiaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<ThongKeDanhGiaDTO> thongKe(int maSP) {
        // Điều kiện hiển thị nằm trong JOIN để sản phẩm chưa có đánh giá vẫn có kết quả.
        return jdbc.query("""
                SELECT sp.MaSP, ROUND(AVG(dg.SoSao), 1) AS diem, COUNT(dg.SoSao) AS soLuot
                FROM sanpham sp
                LEFT JOIN danhgia dg ON dg.MaSP = sp.MaSP AND dg.HienThi = 1
                WHERE sp.MaSP = ? AND sp.TrangThai = 1
                GROUP BY sp.MaSP
                """, (rs, row) -> new ThongKeDanhGiaDTO(rs.getInt("MaSP"),
                        rs.getBigDecimal("diem"), rs.getLong("soLuot")), maSP)
                .stream().findFirst();
    }

    public record Vote(boolean daChon, long soLuot) {}
    public record Review(long maDanhGia, String hoTen, int soSao, String noiDung, String ngayTao,
                         Vote huuIch, List<Long> anh) {}
    public record Page(List<Review> items, long[] counts, long withImages) {}

    @Transactional(readOnly = true)
    public Page list(int product, int stars, int offset, boolean photos, String subject) {
        long[] counts = new long[5];
        jdbc.query("""
                SELECT d.SoSao, COUNT(*) FROM danhgia d
                JOIN sanpham s ON s.MaSP=d.MaSP AND s.TrangThai=1
                WHERE d.MaSP=? AND d.HienThi=1 GROUP BY d.SoSao
                """, rs -> { counts[5-rs.getInt(1)] = rs.getLong(2); }, product);
        long withImages = jdbc.queryForObject("""
                SELECT COUNT(*) FROM danhgia d JOIN sanpham s ON s.MaSP=d.MaSP AND s.TrangThai=1
                WHERE d.MaSP=? AND d.HienThi=1
                AND EXISTS (SELECT 1 FROM anhdanhgia a WHERE a.MaDanhGia=d.MaDanhGia)
                """, Long.class, product);
        var items = jdbc.query("""
                SELECT d.MaDanhGia, k.HoTen, d.SoSao, d.NoiDung, d.NgayTao
                FROM danhgia d JOIN khachhang k ON k.MaKH=d.MaKH
                JOIN sanpham s ON s.MaSP=d.MaSP AND s.TrangThai=1
                WHERE d.MaSP=? AND d.HienThi=1 AND (?=0 OR d.SoSao=?)
                AND (?=0 OR EXISTS (SELECT 1 FROM anhdanhgia a WHERE a.MaDanhGia=d.MaDanhGia))
                ORDER BY d.NgayTao DESC, d.MaDanhGia DESC LIMIT 3 OFFSET ?
                """, (rs, i) -> {
                    long id = rs.getLong(1);
                    var images = jdbc.queryForList(
                            "SELECT MaAnh FROM anhdanhgia WHERE MaDanhGia=? ORDER BY ThuTu", Long.class, id);
                    return new Review(id, rs.getString(2), rs.getInt(3), rs.getString(4),
                            rs.getDate(5).toLocalDate().toString(), vote(id, subject), images);
                }, product, stars, stars, photos ? 1 : 0, offset);
        return new Page(items, counts, withImages);
    }

    private Vote vote(long id, String subject) {
        return jdbc.queryForObject("""
                SELECT COUNT(*), COUNT(CASE WHEN k.CognitoSub=? THEN 1 END)
                FROM danhgiahuuich v JOIN khachhang k ON v.MaKH=k.MaKH WHERE v.MaDanhGia=?
                """, (rs,i) -> new Vote(rs.getLong(2)>0,rs.getLong(1)), subject, id);
    }

    private int customer(String subject) {
        return jdbc.query("""
                SELECT MaKH FROM khachhang WHERE CognitoSub=? AND TrangThai=1 FOR UPDATE
                """, (rs, i) -> rs.getInt(1), subject).stream().findFirst()
                .orElseThrow(() -> new AccessDeniedException("Tài khoản không hoạt động"));
    }

    @Transactional
    public Vote setVote(long id, String subject, boolean helpful) {
        int customer = customer(subject);
        var visible = jdbc.queryForList("""
                SELECT d.MaDanhGia FROM danhgia d JOIN sanpham s ON s.MaSP=d.MaSP
                WHERE d.MaDanhGia=? AND d.HienThi=1 AND s.TrangThai=1 FOR UPDATE
                """, Long.class, id);
        if (visible.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (helpful) {
            jdbc.update("""
                    INSERT INTO danhgiahuuich(MaDanhGia,MaKH) VALUES (?,?)
                    ON DUPLICATE KEY UPDATE MaKH=?
                    """, id, customer, customer);
        } else {
            jdbc.update("DELETE FROM danhgiahuuich WHERE MaDanhGia=? AND MaKH=?", id, customer);
        }
        return vote(id, subject);
    }

    public byte[] photo(long image) {
        return jdbc.query("""
                SELECT a.DuLieu FROM anhdanhgia a JOIN danhgia d ON d.MaDanhGia=a.MaDanhGia
                JOIN sanpham s ON s.MaSP=d.MaSP
                WHERE a.MaAnh=? AND d.HienThi=1 AND s.TrangThai=1
                """, (rs,i) -> rs.getBytes(1), image).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public boolean save(int product, String subject, int stars, String text, List<byte[]> images) {
        int customer = customer(subject);
        if (thongKe(product).isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        jdbc.update("""
                INSERT INTO danhgia (MaSP,MaKH,SoSao,NoiDung,HienThi) VALUES (?,?,?,?,1)
                ON DUPLICATE KEY UPDATE SoSao=?, NoiDung=?, NgayTao=CURRENT_TIMESTAMP
                """, product, customer, stars, text, stars, text);
        // null giữ ảnh cũ, danh sách trống xóa ảnh theo yêu cầu của tác giả.
        if (images != null) {
            long id = jdbc.queryForObject("SELECT MaDanhGia FROM danhgia WHERE MaSP=? AND MaKH=?",
                    Long.class, product, customer);
            jdbc.update("DELETE FROM anhdanhgia WHERE MaDanhGia=?", id);
            for (int i = 0; i < images.size(); i++) {
                jdbc.update("INSERT INTO anhdanhgia(MaDanhGia,ThuTu,DuLieu) VALUES (?,?,?)", id,i+1,images.get(i));
            }
        }
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT HienThi FROM danhgia WHERE MaSP=? AND MaKH=?", Boolean.class, product, customer));
    }
}
