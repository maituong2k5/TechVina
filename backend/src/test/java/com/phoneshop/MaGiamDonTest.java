package com.phoneshop;

import com.phoneshop.service.MaGiamDonService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.*;
import static org.junit.jupiter.api.Assertions.*;

class MaGiamDonTest {
    @Test void validatesAndSavesDiscount() {
        EmbeddedDatabase db = new EmbeddedDatabaseBuilder().generateUniqueName(true)
            .setType(EmbeddedDatabaseType.H2).build();
        try {
            var sql = new JdbcTemplate(db);
            sql.execute("CREATE TABLE magiamdon(Ma VARCHAR, Loai VARCHAR, GiaTri DECIMAL, ToiThieu DECIMAL, ToiDa DECIMAL, BatDau TIMESTAMP, KetThuc TIMESTAMP, HoatDong INT)");
            sql.execute("CREATE TABLE giamgiadonhang(MaDH INT, Ma VARCHAR, SoTienGiam DECIMAL)");
            sql.execute("INSERT INTO magiamdon VALUES ('TEST','FIXED',100000,5000000,NULL,'2020-01-01','2099-01-01',1)");
            var service = new MaGiamDonService(sql);
            var total = BigDecimal.valueOf(5000000);
            assertNotNull(service.calculate("TEST", total.subtract(BigDecimal.ONE)).error());
            assertNotNull(service.calculate("wrong", total).error());
            var discount = service.calculate(" test ", total);
            assertEquals(100000, discount.amount().intValueExact());
            service.save(5, discount);
            assertEquals(100000, sql.queryForObject("SELECT SoTienGiam FROM giamgiadonhang WHERE MaDH=5 AND Ma='TEST'", Integer.class));
            sql.update("UPDATE magiamdon SET KetThuc='2021-01-01'");
            assertNotNull(service.calculate("TEST", total).error());
        } finally {
            db.shutdown();
        }
    }
}