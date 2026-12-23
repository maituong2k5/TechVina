package com.phoneshop.repository;

import com.phoneshop.dto.WarrantyDTO.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Chỉ đọc máy thuộc đơn đã giao. Tách truy vấn của khách theo CognitoSub khỏi tra cứu nội bộ. */
@Repository
public class WarrantyRepository {
    private final JdbcTemplate db;

    public WarrantyRepository(JdbcTemplate db) {
        this.db = db;
    }

    private static final String ITEMS = """
        FROM chitietdonhang c JOIN donhang d ON d.MaDH=c.MaDH
        JOIN khachhang k ON k.MaKH=d.MaKH
        JOIN phienban p ON p.MaPB=c.MaPB JOIN sanpham s ON s.MaSP=p.MaSP
        JOIN danhmuc dm ON dm.MaDanhMuc=s.MaDanhMuc
        """;
    private static final String ELIGIBLE = " WHERE d.MaTrangThai=5 AND dm.TenDanhMuc='Điện thoại' ";
    private static final String OWN = " AND k.CognitoSub=? AND k.TrangThai=1 ";

    private List<Device> devices(String filter, Object key) {
        var result = new ArrayList<Device>();
        db.query("""
            SELECT c.MaCTDH,c.SoLuong,d.MaDH,s.TenSP,m.TenMau,r.DungLuong,
              (SELECT DuongDanAnh FROM anh WHERE MaPB=p.MaPB ORDER BY ThuTuHienThi,MaAnh LIMIT 1) AS image,
              w.ThuTu,w.IMEI,w.DonVi,w.KichHoat,w.SoThang
            """ + ITEMS + """
            LEFT JOIN mausac m ON m.MaMauSac=p.MaMauSac
            LEFT JOIN cauhinhdungluong cf ON cf.MaCHDL=p.MaCHDL LEFT JOIN rom r ON r.MaRom=cf.MaRom
            LEFT JOIN baohanh w ON w.MaCTDH=c.MaCTDH
            """ + ELIGIBLE + filter + " ORDER BY d.NgayDat DESC,c.MaCTDH,w.ThuTu", rs -> {
                int previous = -1, offset = 0;
                while (rs.next()) {
                    int line=rs.getInt(1);
                    // Tạo đủ ô cho cả máy chưa kích hoạt, sau đó điền đúng vị trí theo ThuTu.
                    if (previous!=line) {
                        previous=line;
                        offset=result.size();
                        for (int n=1; n<=rs.getInt(2); n++)
                            result.add(new Device(line,n,rs.getInt(3),rs.getString(4),rs.getString(5),
                                rs.getObject(6,Integer.class),rs.getString(7),null,null,null,0,null));
                    }
                    int unit=rs.getInt(8);
                    if (unit==0) continue;
                    LocalDate start=rs.getObject(11,LocalDate.class);
                    int months=rs.getInt(12);
                    result.set(offset+unit-1,new Device(line,unit,rs.getInt(3),rs.getString(4),rs.getString(5),
                        rs.getObject(6,Integer.class),rs.getString(7),rs.getString(9),rs.getString(10),
                        start,months,start.plusMonths(months)));
                }
                return result;
            },key);
        return result;
    }

    private List<Ticket> tickets(String filter, Object... args) {
        return db.query("SELECT t.MaYC,c.MaCTDH,t.ThuTu,s.TenSP,d.MaDH,t.NoiDung,t.NgayGui,t.TrangThai "
            + ITEMS + " JOIN yeucaubaohanh t ON t.MaCTDH=c.MaCTDH " + ELIGIBLE + filter + " ORDER BY t.MaYC DESC",
            (rs,i)->new Ticket(rs.getInt(1),rs.getInt(2),rs.getInt(3),rs.getString(4),rs.getInt(5),
                rs.getString(6),rs.getObject(7,LocalDateTime.class),rs.getInt(8)),args);
    }


    public List<Device> customerDevices(String sub) { return devices(OWN, sub); }
    public List<Device> orderDevices(int orderId) { return devices(" AND d.MaDH=? ", orderId); }
    public List<Ticket> customerTickets(String sub) { return tickets(OWN, sub); }
    public List<Ticket> allTickets() { return tickets(""); }

    public Optional<LocalDate> lockExpiry(String sub, int line, int unit) {
        return db.query("SELECT w.KichHoat,w.SoThang " + ITEMS +
            " JOIN baohanh w ON w.MaCTDH=c.MaCTDH " + ELIGIBLE + OWN +
            " AND c.MaCTDH=? AND w.ThuTu=? FOR UPDATE",
            (rs,i) -> rs.getObject(1, LocalDate.class).plusMonths(rs.getInt(2)), sub, line, unit)
            .stream().findFirst();
    }

    public boolean hasOpenTicket(int line, int unit) {
        return !db.queryForList("""
            SELECT MaYC FROM yeucaubaohanh
            WHERE MaCTDH=? AND ThuTu=? AND TrangThai<3 FOR UPDATE
            """, line, unit).isEmpty();
    }

    public void insertTicket(int line, int unit, String text, LocalDateTime now) {
        db.update("INSERT INTO yeucaubaohanh(MaCTDH,ThuTu,NoiDung,NgayGui) VALUES(?,?,?,?)",
            line, unit, text, now);
    }

    public Optional<LocalDate> lockOrderDate(int line, int unit) {
        return db.query("SELECT d.NgayDat " + ITEMS + ELIGIBLE +
            " AND c.MaCTDH=? AND c.SoLuong>=? FOR UPDATE",
            (rs,i) -> rs.getTimestamp(1).toLocalDateTime().toLocalDate(), line, unit).stream().findFirst();
    }

    public void insertRegistration(int line, int unit, Registration data) {
        db.update("INSERT INTO baohanh(MaCTDH,ThuTu,IMEI,DonVi,KichHoat,SoThang) VALUES(?,?,?,?,?,?)",
            line, unit, data.imei(), data.provider().strip(), data.start(), data.months());
    }

    // Hai nhân viên cùng xử lý chỉ có một người cập nhật được trạng thái cũ.
    public boolean advance(int id, int status) {
        return db.update("UPDATE yeucaubaohanh SET TrangThai=? WHERE MaYC=? AND TrangThai=?",
            status, id, status - 1) == 1;
    }
}
