package com.phoneshop.repository;

import com.phoneshop.dto.TrackingDTO.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class TrackingRepository {
    private final JdbcTemplate db;

    public TrackingRepository(JdbcTemplate db) { this.db = db; }

    // Khóa đơn trước khi ghi, để nhân viên và khách không cập nhật dựa trên hai trạng thái khác nhau.
    public int owned(int id, String subject, boolean lock) {
        return db.query("""
            SELECT d.MaTrangThai FROM donhang d JOIN khachhang k ON k.MaKH=d.MaKH
            WHERE d.MaDH=? AND k.CognitoSub=? AND k.TrangThai=1
            """ + (lock ? " FOR UPDATE" : ""), rs -> {
                if (!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                return rs.getInt(1);
            }, id, subject);
    }

    public Tracking tracking(int id) {
        var events = db.query("""
            SELECT MaTrangThai,ThoiGian FROM lichsudonhang WHERE MaDH=? ORDER BY ThoiGian DESC,MaTrangThai DESC
            """, (rs,i)->new Event(rs.getInt(1),rs.getObject(2,LocalDateTime.class)),id);
        return db.query("""
            SELECT d.MaTrangThai,v.* FROM donhang d LEFT JOIN vanchuyendonhang v ON v.MaDH=d.MaDH
            WHERE d.MaDH=?
            """,rs->{
            if (!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            return new Tracking(rs.getInt("MaTrangThai"),rs.getObject("XacNhanNhan",LocalDateTime.class),
                rs.getObject("YeuCauHoTro",LocalDateTime.class),
                new Shipment(rs.getString("DonVi"),rs.getString("MaVanDon"),
                    rs.getObject("GiaoTu",LocalDate.class),rs.getObject("GiaoDen",LocalDate.class)),events);
        },id);
    }


    public void markReceived(int id) {
        db.update("""
            INSERT INTO vanchuyendonhang(MaDH,XacNhanNhan) VALUES(?,NOW())
            ON DUPLICATE KEY UPDATE XacNhanNhan=COALESCE(XacNhanNhan,NOW())
            """,id);
    }

    public void requestSupport(int id) {
        db.update("""
            INSERT INTO vanchuyendonhang(MaDH,YeuCauHoTro) VALUES(?,NOW())
            ON DUPLICATE KEY UPDATE YeuCauHoTro=COALESCE(YeuCauHoTro,NOW())
            """,id);
    }

    public List<Support> requests() {
        return db.query("SELECT MaDH,YeuCauHoTro FROM vanchuyendonhang WHERE YeuCauHoTro IS NOT NULL ORDER BY YeuCauHoTro",
            (rs,i)->new Support(rs.getInt(1),rs.getObject(2,LocalDateTime.class)));
    }


    public void resolve(int id) {
        db.update("UPDATE vanchuyendonhang SET YeuCauHoTro=NULL WHERE MaDH=?", id);
    }

    public List<Integer> lockStatus(int id) {
        return db.queryForList("SELECT MaTrangThai FROM donhang WHERE MaDH=? FOR UPDATE", Integer.class, id);
    }

    public void saveShipment(int id, Shipment s) {
        db.update("""
            INSERT INTO vanchuyendonhang(MaDH,DonVi,MaVanDon,GiaoTu,GiaoDen) VALUES(?,?,?,?,?)
            ON DUPLICATE KEY UPDATE DonVi=?,MaVanDon=?,GiaoTu=?,GiaoDen=?
            """,id,s.carrier().strip(),s.code().strip(),s.start(),s.end(),
            s.carrier().strip(),s.code().strip(),s.start(),s.end());
    }
}
