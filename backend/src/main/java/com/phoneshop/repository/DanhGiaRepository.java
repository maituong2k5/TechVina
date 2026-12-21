package com.phoneshop.repository;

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
}
