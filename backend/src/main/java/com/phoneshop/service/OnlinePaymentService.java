package com.phoneshop.service;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OnlinePaymentService {
    private final JdbcTemplate db;
    private final PaymentGateway gateway;
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    public OnlinePaymentService(JdbcTemplate db, PaymentGateway gateway) {
        this.db = db;
        this.gateway = gateway;
    }

    public Map<String,Boolean> methods() {
        return Map.of("VIETQR",gateway.enabled());
    }

    public void register(int id, String method, BigDecimal total) {
        if ("COD".equals(method)) return;
        if (!"VIETQR".equals(method) || !gateway.enabled())
            throw new IllegalArgumentException("Phương thức thanh toán không khả dụng.");
        if (total.signum() <= 0 || total.stripTrailingZeros().scale() > 0)
            throw new IllegalArgumentException("Số tiền phải là số nguyên dương VND.");
        var now = LocalDateTime.now(VN).withNano(0);
        String ref = "TV" + id + "X" + UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);
        db.update("""
            INSERT INTO giaodichonline(MaDH,ThamChieu,Kenh,BatDau,HetHan,TaiKhoanNhan,TenNguoiNhan)
            VALUES (?,?,'VIETQR',?,?,?,?)
            """,id,ref,now,now.plusMinutes(15),gateway.account(),gateway.holder());
    }

    public Map<String,Object> details(int id,String sub) {
        return db.query("""
            SELECT t.PhuongThuc,t.SoTien,t.TrangThai,d.MaTrangThai,g.*
            FROM thanhtoan t JOIN donhang d ON d.MaDH=t.MaDH
            JOIN khachhang k ON k.MaKH=d.MaKH LEFT JOIN giaodichonline g ON g.MaDH=t.MaDH
            WHERE k.CognitoSub=? AND k.TrangThai=1 AND d.MaDH=?
            """,rs->{
            if (!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            var view = new HashMap<String,Object>();
            String method=rs.getString("PhuongThuc");
            view.put("id",id);
            view.put("method",method);
            view.put("total",rs.getBigDecimal("SoTien"));
            view.put("ref",rs.getString("ThamChieu"));
            String status=rs.getInt("MaTrangThai")==6?"CANCELLED":
                "DA_THANH_TOAN".equals(rs.getString("TrangThai"))?"PAID":"PENDING";
            if ("PENDING".equals(status) && "VIETQR".equals(method)) {
                if (!gateway.enabled() || !gateway.account().equals(rs.getString("TaiKhoanNhan"))) status="UNAVAILABLE";
                else {
                    var end=rs.getTimestamp("HetHan").toLocalDateTime();
                    view.put("expires",end.atZone(VN).toInstant());
                    if (!end.isAfter(LocalDateTime.now(VN))) status="EXPIRED";
                    else {
                        view.put("account",rs.getString("TaiKhoanNhan"));
                        view.put("name",rs.getString("TenNguoiNhan"));
                        view.put("bank","VietinBank");
                        view.put("bin","970415");
                    }
                }
            }
            view.put("status",status);
            return view;
        },sub,id);
    }

    public record Pending(int id, String ref, BigDecimal total, LocalDateTime created, String account) {}
    public record Receipt(String ref, BigDecimal amount, String transaction) {}

    public List<Pending> pending() {
        return db.query("""
            SELECT g.MaDH,g.ThamChieu,t.SoTien,g.BatDau,g.TaiKhoanNhan FROM giaodichonline g
            JOIN thanhtoan t ON t.MaDH=g.MaDH JOIN donhang d ON d.MaDH=t.MaDH
            WHERE t.PhuongThuc='VIETQR' AND g.Kenh='VIETQR' AND t.TrangThai='CHUA_THANH_TOAN'
            AND d.MaTrangThai<>6 ORDER BY g.MaDH DESC
            """,(rs,i)->new Pending(rs.getInt(1),rs.getString(2),rs.getBigDecimal(3),
                rs.getTimestamp(4).toLocalDateTime(),rs.getString(5)));
    }

    // Only call after verifying the provider signature, bank and incoming direction.
    @Transactional
    public boolean confirmIncoming(String account, Receipt receipt, LocalDateTime creditedAt, String provider) {
        if (!gateway.enabled() || !gateway.account().equals(account) || creditedAt == null
                || receipt == null || receipt.ref() == null || receipt.amount() == null
                || receipt.amount().signum() <= 0 || receipt.transaction() == null
                || !receipt.transaction().matches("[A-Za-z0-9._/-]{3,80}")
                || provider == null || !provider.matches("[A-Za-z0-9_-]{1,32}")) return false;

        var ids = db.queryForList("""
            SELECT MaDH FROM giaodichonline
            WHERE Kenh='VIETQR' AND ThamChieu=? AND TaiKhoanNhan=?
              AND BatDau<=? AND HetHan>?
            """, Integer.class, receipt.ref(), account, creditedAt, creditedAt);
        if (ids.size() != 1) return false;
        int id = ids.get(0);
        var states = db.queryForList("SELECT MaTrangThai FROM donhang WHERE MaDH=? FOR UPDATE", Integer.class, id);
        if (states.isEmpty() || states.get(0) == 6) return false;

        var matches = db.queryForList("""
            SELECT g.MaGiaoDich, t.TrangThai FROM giaodichonline g
            JOIN thanhtoan t ON t.MaDH=g.MaDH JOIN donhang d ON d.MaDH=g.MaDH
            WHERE g.MaDH=? AND g.ThamChieu=? AND g.TaiKhoanNhan=?
              AND t.PhuongThuc='VIETQR' AND t.SoTien=? AND t.SoTien=d.TongTien FOR UPDATE
            """, id, receipt.ref(), account, receipt.amount());
        if (matches.size() != 1) return false;
        var row = matches.get(0);
        if (row.get("MaGiaoDich") != null)
            return receipt.transaction().equalsIgnoreCase(row.get("MaGiaoDich").toString())
                    && "DA_THANH_TOAN".equals(row.get("TrangThai"));
        if (!"CHUA_THANH_TOAN".equals(row.get("TrangThai"))) return false;
        confirm(id, receipt, "webhook/" + provider);
        return true;
    }

    // Lock the order before payment, in the same order as cancellation.
    @Transactional
    public void confirm(int id, Receipt receipt, String actor) {
        if (receipt == null || receipt.transaction()==null || !receipt.transaction().strip().matches("[A-Za-z0-9._/-]{3,80}")
                || receipt.amount()==null || actor==null || actor.isBlank())
            throw new IllegalArgumentException("Thiếu thông tin giao dịch ngân hàng.");
        var rows=db.queryForList("SELECT MaTrangThai FROM donhang WHERE MaDH=? FOR UPDATE",Integer.class,id);
        if (rows.isEmpty() || rows.get(0)==6) throw new ResponseStatusException(HttpStatus.CONFLICT,"Đơn đã hủy hoặc không tồn tại.");
        int updated=db.update("""
            UPDATE giaodichonline SET MaGiaoDich=?, NguoiXacNhan=?
            WHERE MaDH=? AND Kenh='VIETQR' AND ThamChieu=? AND MaGiaoDich IS NULL
            """,receipt.transaction().strip().toUpperCase(Locale.ROOT),actor,id,receipt.ref());
        if (updated!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"Sai nội dung hoặc đã xác nhận.");
        if (db.update("""
            UPDATE thanhtoan SET TrangThai='DA_THANH_TOAN',NgayThanhToan=?
            WHERE MaDH=? AND PhuongThuc='VIETQR' AND TrangThai='CHUA_THANH_TOAN' AND SoTien=?
            AND SoTien=(SELECT TongTien FROM donhang WHERE MaDH=?)
            """,LocalDateTime.now(),id,receipt.amount(),id)!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Số tiền hoặc trạng thái không khớp.");
    }
}