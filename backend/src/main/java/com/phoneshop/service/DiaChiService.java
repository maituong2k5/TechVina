package com.phoneshop.service;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DiaChiService {
    private final JdbcTemplate db;
    public DiaChiService(JdbcTemplate db) { this.db = db; }

    public record Info(String hoTenNguoiNhan, String soDienThoaiNguoiNhan, String emailNhanHang,
                       String tinhThanh, String quanHuyen, String phuongXa, String diaChiChiTiet) {}
    public record Address(Integer id, Info info, String mode, Integer province, Integer district, boolean macDinh, String label) {}

    private int customer(String sub, boolean lock) {
        return db.query("SELECT MaKH FROM khachhang WHERE CognitoSub=? AND TrangThai=1" +
            (lock ? " FOR UPDATE" : ""), rs -> {
                if (!rs.next()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                return rs.getInt(1);
            }, sub);
    }

    private List<Address> list(int owner) {
        return db.query("""
            SELECT * FROM diachi WHERE MaKH=? AND TrangThai=1 ORDER BY MacDinh DESC, MaDiaChi DESC
            """, (rs,i) -> {
                String district = rs.getString("QuanHuyen");
                var info = new Info(rs.getString("HoTenNguoiNhan"), rs.getString("SoDienThoai"),
                    rs.getString("EmailNhanHang"),rs.getString("TinhThanh"), district == null ? "" : district,
                    rs.getString("PhuongXa"),rs.getString("DiaChiChiTiet"));
                return new Address(rs.getInt("MaDiaChi"),info,district == null || district.isBlank() ? "new" : "old",
                    rs.getObject("MaTinh",Integer.class),rs.getObject("MaQuan",Integer.class),rs.getBoolean("MacDinh"),rs.getString("NhanDiaChi"));
            },owner);
    }

    public List<Address> list(String sub) { return list(customer(sub,false)); }

    private static String required(String s, int max) {
        if (s == null || s.isBlank() || s.length() > max) throw new IllegalArgumentException("Thông tin địa chỉ không hợp lệ.");
        return s.strip();
    }

    private void check(int owner,int id) {
        if (!Boolean.TRUE.equals(db.queryForObject(
                "SELECT COUNT(*)>0 FROM diachi WHERE MaKH=? AND MaDiaChi=? AND TrangThai=1",
                Boolean.class,owner,id))) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @Transactional
    public List<Address> save(String sub,Integer id,Address address) {
        int owner = customer(sub,true);
        Info a = address.info();
        boolean old = "old".equals(address.mode());
        if (a == null || (!old && !"new".equals(address.mode()))) throw new IllegalArgumentException("Địa chỉ không hợp lệ.");
        String phone = required(a.soDienThoaiNguoiNhan(),20).replaceAll("\\s","");
        String email = required(a.emailNhanHang(),254);
        if (!phone.matches("0[0-9]{9}") || !email.matches("[^@\\s]+@[^@\\s]+"))
            throw new IllegalArgumentException("Kiểm tra số điện thoại và email.");
        String name = required(a.hoTenNguoiNhan(),100);
        String city = required(a.tinhThanh(),100);
        String district = old ? required(a.quanHuyen(),100) : null;
        String ward = required(a.phuongXa(),100);
        String street = required(a.diaChiChiTiet(),255);
        Integer districtCode = old ? address.district() : null;
        String label = address.label();
        if (label != null && !List.of("home", "office", "other").contains(label))
            throw new IllegalArgumentException("Nhãn địa chỉ không hợp lệ.");
        if (id == null) {
            boolean first = list(owner).isEmpty();
            db.update("""
                INSERT INTO diachi(MaKH,HoTenNguoiNhan,SoDienThoai,EmailNhanHang,TinhThanh,QuanHuyen,
                    PhuongXa,DiaChiChiTiet,MaTinh,MaQuan,MacDinh,TrangThai,NhanDiaChi) VALUES (?,?,?,?,?,?,?,?,?,?,?,1,?)
                """,owner,name,phone,email,city,district,ward,street,address.province(),districtCode,first,label);
        } else {
            check(owner,id);
            db.update("""
                UPDATE diachi SET HoTenNguoiNhan=?,SoDienThoai=?,EmailNhanHang=?,TinhThanh=?,QuanHuyen=?,
                    PhuongXa=?,DiaChiChiTiet=?,MaTinh=?,MaQuan=?,NhanDiaChi=COALESCE(?,NhanDiaChi) WHERE MaKH=? AND MaDiaChi=?
                """,name,phone,email,city,district,ward,street,address.province(),districtCode,label,owner,id);
        }
        return list(owner);
    }

    @Transactional
    public List<Address> makeDefault(String sub,int id) {
        int owner = customer(sub,true);
        check(owner,id);
        db.update("UPDATE diachi SET MacDinh=CASE WHEN MaDiaChi=? THEN 1 ELSE 0 END WHERE MaKH=? AND TrangThai=1",id,owner);
        return list(owner);
    }

    @Transactional
    public List<Address> delete(String sub,int id) {
        int owner = customer(sub,true);
        check(owner,id);
        db.update("DELETE FROM diachi WHERE MaKH=? AND MaDiaChi=?",owner,id);
        var remaining = list(owner);
        if (!remaining.isEmpty() && !remaining.get(0).macDinh()) {
            db.update("UPDATE diachi SET MacDinh=1 WHERE MaKH=? AND MaDiaChi=?",owner,remaining.get(0).id());
            return list(owner);
        }
        return remaining;
    }
}