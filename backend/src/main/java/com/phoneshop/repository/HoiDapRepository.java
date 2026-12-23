package com.phoneshop.repository;

import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class HoiDapRepository {
    private final JdbcTemplate jdbc;

    public HoiDapRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Message(long id, String hoTen, String noiDung, String ngayTao, boolean staff) {}
    public record ThreadItem(Message question, List<Message> replies) {}
    public record Page(List<ThreadItem> items, boolean hasMore) {}

    private static final String SELECT = """
            SELECT h.MaHoiDap, k.HoTen, h.NoiDung, h.NgayTao, h.MaNhanVien
            FROM hoidap h
            JOIN sanpham s ON s.MaSP=h.MaSP AND s.TrangThai=1
            LEFT JOIN khachhang k ON k.MaKH=h.MaKH
            WHERE h.MaSP=? AND h.HienThi=1
            """;

    private Message read(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        boolean staff = rs.getObject("MaNhanVien") != null;
        return new Message(rs.getLong("MaHoiDap"), staff ? "TechVina" : rs.getString("HoTen"),
                rs.getString("NoiDung"), rs.getDate("NgayTao").toLocalDate().toString(), staff);
    }

    @Transactional(readOnly=true)
    public Page list(int product, long before) {
        var roots = jdbc.query(SELECT + """
                 AND h.MaCauHoi IS NULL AND h.MaHoiDap < ?
                 ORDER BY h.MaHoiDap DESC LIMIT 3
                """, this::read, product, before);
        List<ThreadItem> items = new ArrayList<>();
        for (var root : roots.stream().limit(2).toList()) {
            var replies = jdbc.query(SELECT + " AND h.MaCauHoi=? ORDER BY h.MaHoiDap",
                    this::read, product, root.id());
            items.add(new ThreadItem(root, replies));
        }
        return new Page(items, roots.size() > 2);
    }

    @Transactional
    public void publish(int product, Long parent, String subject, boolean staff, String text) {
        if (staff && parent == null) throw new AccessDeniedException("Chỉ khách hàng được đặt câu hỏi.");
        String lookup = staff
                ? "SELECT MaNhanVien FROM nhanvien WHERE CognitoSub=? AND TrangThai=1"
                : "SELECT MaKH FROM khachhang WHERE CognitoSub=? AND TrangThai=1";
        int author = jdbc.query(lookup, (rs, i) -> rs.getInt(1), subject).stream().findFirst()
                .orElseThrow(() -> new AccessDeniedException("Tài khoản không hoạt động."));
        int inserted = jdbc.update("""
                INSERT INTO hoidap (MaSP,MaCauHoi,MaKH,MaNhanVien,NoiDung)
                SELECT s.MaSP,?,?,?,? FROM sanpham s
                LEFT JOIN hoidap h ON h.MaHoiDap=? AND h.MaSP=s.MaSP AND h.HienThi=1 AND h.MaCauHoi IS NULL
                WHERE s.MaSP=? AND s.TrangThai=1 AND (? IS NULL OR h.MaHoiDap IS NOT NULL)
                """, parent, staff ? null : author, staff ? author : null, text, parent, product, parent);
        if (inserted != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm hoặc câu hỏi.");
    }
}