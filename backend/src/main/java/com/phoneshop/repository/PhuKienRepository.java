package com.phoneshop.repository;

import com.phoneshop.dto.PhuKienDTO.Item;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PhuKienRepository {
    private final JdbcTemplate jdbc;

    public PhuKienRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    // Chỉ lấy phụ kiện được cấu hình cho mẫu máy và vẫn đang bán.
    public List<Item> findForPhone(int maSP) {
        return jdbc.query("""
                SELECT s.MaSP,p.MaPB,p.SKU,s.TenSP,m.TenMau,
                       (SELECT a.DuongDanAnh FROM anh a WHERE a.MaPB=p.MaPB ORDER BY a.ThuTuHienThi, a.MaAnh LIMIT 1)
                FROM phukienmuakem pk
                JOIN sanpham phone ON phone.MaSP=pk.MaSP AND phone.TrangThai=1
                JOIN phienban p ON p.MaPB=pk.MaPB
                JOIN sanpham s ON s.MaSP=p.MaSP AND s.TrangThai=1
                JOIN danhmuc d ON d.MaDanhMuc=s.MaDanhMuc AND d.TrangThai=1 AND d.TenDanhMuc='Phụ kiện'
                JOIN mausac m ON m.MaMauSac=p.MaMauSac
                WHERE pk.MaSP=? ORDER BY pk.ThuTu,p.MaPB
                """, (rs,i) -> new Item(rs.getInt(1),rs.getInt(2),rs.getString(3),rs.getString(4),
                        rs.getString(5),rs.getString(6)), maSP);
    }
}
