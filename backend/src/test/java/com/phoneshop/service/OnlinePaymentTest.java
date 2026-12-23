package com.phoneshop.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.*;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class OnlinePaymentTest {
    @Test void reconcileBankStatement() {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var db = new JdbcTemplate(database);
            var tx = new TransactionTemplate(new DataSourceTransactionManager(database));
            db.execute("CREATE TABLE khachhang(MaKH INT,CognitoSub VARCHAR,TrangThai INT)");
            db.execute("INSERT INTO khachhang VALUES(1,'owner',1)");
            db.execute("CREATE TABLE donhang(MaDH INT PRIMARY KEY,MaKH INT,MaTrangThai INT,TongTien DECIMAL)");
            db.execute("CREATE TABLE thanhtoan(MaDH INT,PhuongThuc VARCHAR,TrangThai VARCHAR,SoTien DECIMAL,NgayThanhToan TIMESTAMP)");
            db.execute("CREATE TABLE giaodichonline(MaDH INT PRIMARY KEY,ThamChieu VARCHAR,Kenh VARCHAR,MaGiaoDich VARCHAR,BatDau TIMESTAMP,HetHan TIMESTAMP,TaiKhoanNhan VARCHAR,TenNguoiNhan VARCHAR,NguoiXacNhan VARCHAR, UNIQUE(Kenh,MaGiaoDich))");
            db.execute("INSERT INTO donhang VALUES(1,1,1,500000),(2,1,1,500000),(3,1,6,500000)");
            db.execute("INSERT INTO thanhtoan SELECT MaDH,'VIETQR','CHUA_THANH_TOAN',TongTien,NULL FROM donhang");
            var env = new MockEnvironment();
            var service = new OnlinePaymentService(db,new PaymentGateway(env));
            var amount=BigDecimal.valueOf(500000);
            assertThrows(IllegalArgumentException.class,()->service.register(1,"VIETQR",amount));
            env.setProperty("VIETQR_ACCOUNT","000000000");
            env.setProperty("VIETQR_ACCOUNT_NAME","TEST");
            for(int id=1;id<=3;id++) service.register(id,"VIETQR",amount);
            assertThrows(ResponseStatusException.class,()->service.details(1,"other"));
            assertEquals(2,service.pending().size());
            var qr=service.details(1,"owner");
            assertEquals("970415",qr.get("bin"));
            String ref=qr.get("ref").toString();
            var good=new OnlinePaymentService.Receipt(ref,amount,"TEST123");
            var wrong=new OnlinePaymentService.Receipt(ref,BigDecimal.ONE,"TEST123");
            assertThrows(ResponseStatusException.class,()->tx.executeWithoutResult(s->service.confirm(1,wrong,"staff")));
            assertThrows(ResponseStatusException.class,()->service.confirm(3,good,"staff"));
            assertThrows(ResponseStatusException.class,()->service.confirm(2,good,"staff"));
            tx.executeWithoutResult(s->service.confirm(1,good,"staff"));
            assertThrows(ResponseStatusException.class,()->service.confirm(1,good,"staff"));
            var duplicate=new OnlinePaymentService.Receipt(service.pending().get(0).ref(),amount,"TEST123");
            assertThrows(org.springframework.dao.DuplicateKeyException.class,()->service.confirm(2,duplicate,"staff"));
            assertEquals("PAID",service.details(1,"owner").get("status"));
            assertEquals("PENDING",service.details(2,"owner").get("status"));
        } finally { database.shutdown(); }
    }
}