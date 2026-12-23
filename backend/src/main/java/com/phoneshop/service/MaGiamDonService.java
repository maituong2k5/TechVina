package com.phoneshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class MaGiamDonService {
    private final JdbcTemplate db;

    public MaGiamDonService(JdbcTemplate db) { this.db = db; }

    public record Discount(String code, BigDecimal amount, String error) {}

    public Discount calculate(String input, BigDecimal subtotal) {
        if (input == null || input.isBlank()) return new Discount(null, BigDecimal.ZERO, null);
        String code = input.strip().toUpperCase(Locale.ROOT);
        Discount invalid = new Discount(null, BigDecimal.ZERO, "Mã giảm giá không hợp lệ hoặc đã hết hạn.");
        if (!code.matches("[A-Z0-9_-]{1,32}")) return invalid;
        LocalDateTime now = LocalDateTime.now();
        return db.query("""
            SELECT Loai, GiaTri, ToiThieu, ToiDa FROM magiamdon
            WHERE Ma=? AND HoatDong=1 AND BatDau<=? AND KetThuc>?
            """, rs -> {
            if (!rs.next()) return invalid;
            BigDecimal min = rs.getBigDecimal("ToiThieu");
            if (subtotal.compareTo(min) < 0)
                return new Discount(null, BigDecimal.ZERO, "Đơn hàng cần đạt tối thiểu "
                        + String.format(Locale.forLanguageTag("vi-VN"), "%,.0f ₫.", min));
            BigDecimal amount = rs.getBigDecimal("GiaTri");
            if ("PERCENT".equals(rs.getString("Loai")))
                amount = subtotal.multiply(amount).movePointLeft(2).setScale(0, RoundingMode.HALF_UP);
            BigDecimal cap = rs.getBigDecimal("ToiDa");
            if (cap != null) amount = amount.min(cap);
            if (amount.signum() <= 0 || amount.compareTo(subtotal) >= 0) return invalid;
            return new Discount(code, amount, null);
        }, code, now, now);
    }

    public void save(Integer orderId, Discount discount) {
        if (discount.code() != null)
            db.update("INSERT INTO giamgiadonhang(MaDH,Ma,SoTienGiam) VALUES(?,?,?)",
                orderId, discount.code(), discount.amount());
    }
}