package com.phoneshop.repository;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.phoneshop.dto.HangDTO;

@Repository
public class HangCongKhaiRepository {
    private final JdbcTemplate jdbc;

    public HangCongKhaiRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<HangDTO> layHangHoatDong() {
        return jdbc.query("""
                SELECT MaHang, TenHang
                FROM hang
                WHERE TrangThai = 1
                ORDER BY TenHang, MaHang
                """, (rs, index) -> new HangDTO(rs.getInt("MaHang"), rs.getString("TenHang")));
    }
}
