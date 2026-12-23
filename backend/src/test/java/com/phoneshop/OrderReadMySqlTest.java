package com.phoneshop;

import com.phoneshop.service.DonHangService;
import com.phoneshop.service.TrackingService;
import com.phoneshop.service.WarrantyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@SpringBootTest
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "TECHVINA_MYSQL_TEST", matches = "true")
@Transactional(readOnly = true)
class OrderReadMySqlTest {
    @Autowired JdbcTemplate db;
    @Autowired DonHangService orders;
    @Autowired TrackingService tracking;
    @Autowired WarrantyService warranty;
    @Autowired com.phoneshop.repository.TonKhoRepository inventory;

    @Test
    void cartTotalsMatchStockByVariant() {
        var ids = db.queryForList("""
            SELECT p.MaPB FROM phienban p JOIN sanpham s ON s.MaSP=p.MaSP
            JOIN tonkho t ON t.MaPB=p.MaPB WHERE s.TrangThai=1 GROUP BY p.MaPB LIMIT 5
            """, Integer.class);
        assumeFalse(ids.isEmpty());
        var rows = inventory.stockForCart(java.util.Set.copyOf(ids));
        assertEquals(ids.size(), rows.size());
        for (var row : rows) {
            assertEquals(inventory.tinhTongSoLuongTon(row.getVariantId()), row.getQuantity());
        }
    }

    @Test
    void listAndDetailMatchStoredLines() {
        // Chọn khách có đơn thật ở môi trường thử nghiệm, không ghi thông tin cá nhân ra log.
        var customers = db.queryForList("""
            SELECT k.CognitoSub FROM khachhang k JOIN donhang d ON d.MaKH=k.MaKH
            WHERE k.TrangThai=1 AND k.CognitoSub IS NOT NULL
            GROUP BY k.CognitoSub ORDER BY COUNT(*) DESC LIMIT 1
            """, String.class);
        assumeFalse(customers.isEmpty(), "Cần tài khoản thử có đơn hàng");
        String sub = customers.get(0);
        var list = orders.layDanhSachDonHang(sub);
        assertFalse(list.isEmpty());
        for (var order : list) {
            int id = order.getMaDH();
            var lines = order.getDanhSachSanPham();
            assertEquals(db.queryForObject("SELECT COUNT(*) FROM chitietdonhang WHERE MaDH=?", Integer.class, id),
                         lines.size());
            var detail = orders.layChiTietDonHang(id, sub);
            assertEquals(lines.size(), detail.getDanhSachSanPham().size());
            for (var item : lines) {
                var covers = db.queryForList("""
                    SELECT DuongDanAnh FROM anh WHERE MaPB=? ORDER BY ThuTuHienThi, MaAnh LIMIT 1
                    """, String.class, item.getMaPB());
                assertEquals(covers.isEmpty() ? null : covers.get(0), item.getAnh());
            }
            assertNotNull(tracking.detail(id, sub));
        }
        assertNotNull(warranty.list(sub));
    }
}
