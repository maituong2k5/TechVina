package com.phoneshop.repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.phoneshop.dto.SanPhamNoiBatDTO;
import com.phoneshop.dto.FlashSaleDTO;
import com.phoneshop.dto.TrangDienThoai;

@Repository
public class DienThoaiRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public DienThoaiRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Tách các quan hệ một-nhiều để số ảnh và khuyến mãi không làm tăng tổng tồn kho.
    private static final String PHIEN_BAN = """
        SELECT sp.MaSP, pb.MaPB, sp.TenSP, h.TenHang, dm.TenDanhMuc,
               r.DungLuong AS ramGB, o.DungLuong AS romGB, g.Gia AS giaGoc,
               COALESCE((SELECT SUM(t.SoLuongTon) FROM tonkho t WHERE t.MaPB = pb.MaPB), 0) AS ton,
               (SELECT a.DuongDanAnh FROM anh a WHERE a.MaPB = pb.MaPB
                ORDER BY a.ThuTuHienThi, a.MaAnh LIMIT 1) AS anhDaiDien,
               g.Gia - LEAST(g.Gia, GREATEST(0, COALESCE((
                   SELECT MAX(CASE UPPER(gg.LoaiGiamGia)
                       WHEN 'PERCENT' THEN ROUND(g.Gia * COALESCE(ct.GiaTriGiamRieng, gg.GiaTriGiam) / 100, 2)
                       WHEN 'FIXED' THEN COALESCE(ct.GiaTriGiamRieng, gg.GiaTriGiam)
                       ELSE 0 END)
                   FROM chitietgiamgia ct JOIN giamgia gg ON gg.MaGiamGia = ct.MaGiamGia
                   WHERE ct.MaPB = pb.MaPB AND gg.TrangThai = 1
                     AND :now BETWEEN gg.NgayBatDau AND gg.NgayKetThuc
               ), 0))) AS giaSauGiam
        FROM sanpham sp
        JOIN hang h ON h.MaHang = sp.MaHang AND h.TrangThai = 1
        JOIN danhmuc dm ON dm.MaDanhMuc = sp.MaDanhMuc AND dm.TrangThai = 1
        JOIN phienban pb ON pb.MaSP = sp.MaSP
        JOIN cauhinhdungluong ch ON ch.MaCHDL = pb.MaCHDL
        JOIN ram r ON r.MaRam = ch.MaRam
        JOIN rom o ON o.MaRom = ch.MaRom
        JOIN lichsugia g ON g.MaLSG = (
            SELECT ls.MaLSG FROM lichsugia ls WHERE ls.MaPB = pb.MaPB
              AND ls.NgayKetThuc IS NULL AND ls.NgayBatDau <= :now
            ORDER BY ls.NgayBatDau DESC, ls.MaLSG DESC LIMIT 1)
        WHERE sp.TrangThai = 1 AND dm.TenDanhMuc = 'Điện thoại'
          AND (:keyword = '' OR LOCATE(LOWER(:keyword), LOWER(sp.TenSP)) > 0)
          AND (:hang = '' OR LOWER(h.TenHang) = LOWER(:hang))
        """;

    // Lọc giá trước khi chọn một phiên bản đại diện cho mỗi mẫu điện thoại.
    private static final String DANH_SACH = """
        FROM (
            SELECT v.*, ROW_NUMBER() OVER (
                PARTITION BY v.MaSP
                ORDER BY CASE WHEN v.ton > 0 THEN 0 ELSE 1 END, v.giaSauGiam, v.MaPB
            ) AS thuTu
            FROM (
        """ + PHIEN_BAN + """
            ) v
            WHERE v.anhDaiDien IS NOT NULL
              AND (:minPrice IS NULL OR v.giaSauGiam >= :minPrice)
              AND (:maxPrice IS NULL OR v.giaSauGiam <= :maxPrice)
        ) ds WHERE ds.thuTu = 1
        """;

    // Tổng hợp theo mẫu trước khi ghép với phiên bản đại diện để không đếm trùng.
    private static final String BAN_CHAY = "SELECT ds.* FROM (SELECT ds.* " + DANH_SACH + """
        ) ds
        JOIN (
            SELECT pb.MaSP, SUM(ct.SoLuong) AS daBan
            FROM donhang dh
            JOIN trangthaidonhang tt ON tt.MaTrangThai = dh.MaTrangThai
            JOIN chitietdonhang ct ON ct.MaDH = dh.MaDH
            JOIN phienban pb ON pb.MaPB = ct.MaPB
            WHERE tt.TenTrangThai = 'Đã giao'
            GROUP BY pb.MaSP
            HAVING SUM(ct.SoLuong) > 0
        ) bxh ON bxh.MaSP = ds.MaSP
        ORDER BY bxh.daBan DESC, ds.MaSP ASC
        LIMIT :limit
        """;

    // Chỉ mục điện thoại mới phụ thuộc vào cột NgayLenKe của migration V3.
    private static final String MOI = "SELECT ds.* FROM (SELECT ds.* " + DANH_SACH + """
        ) ds
        JOIN sanpham sp ON sp.MaSP = ds.MaSP
        WHERE sp.NgayLenKe IS NOT NULL AND sp.NgayLenKe <= :now
        ORDER BY sp.NgayLenKe DESC, ds.MaSP DESC
        LIMIT :limit
        """;

    // Chỉ xếp hạng các đợt có máy còn hàng và thực sự hưởng mức giảm tốt nhất.
    // Chọn phiên bản trong từng đợt trước khi giới hạn số mẫu hiển thị.
    private static final String FLASH_SALE = """
        SELECT x.* FROM (
            SELECT v.*, gg.MaGiamGia, gg.TenGiamGia, gg.NgayBatDau, gg.NgayKetThuc,
                   DENSE_RANK() OVER (ORDER BY gg.NgayKetThuc, gg.MaGiamGia) AS dot,
                   ROW_NUMBER() OVER (PARTITION BY gg.MaGiamGia, v.MaSP
                                      ORDER BY v.giaSauGiam, v.MaPB) AS thuTu
            FROM (
        """ + PHIEN_BAN + """
            ) v
            JOIN chitietgiamgia ct ON ct.MaPB = v.MaPB
            JOIN giamgia gg ON gg.MaGiamGia = ct.MaGiamGia
            WHERE gg.FlashSale = 1 AND gg.TrangThai = 1
              AND gg.NgayBatDau <= :now AND gg.NgayKetThuc > :now
              AND v.ton > 0 AND v.anhDaiDien IS NOT NULL AND v.giaSauGiam < v.giaGoc
              AND v.giaGoc - v.giaSauGiam <= CASE UPPER(gg.LoaiGiamGia)
                  WHEN 'PERCENT' THEN ROUND(v.giaGoc * COALESCE(ct.GiaTriGiamRieng, gg.GiaTriGiam) / 100, 2)
                  WHEN 'FIXED' THEN COALESCE(ct.GiaTriGiamRieng, gg.GiaTriGiam)
                  ELSE 0 END
        ) x
        WHERE x.dot = 1 AND x.thuTu = 1
        ORDER BY (x.giaGoc - x.giaSauGiam) DESC, x.MaSP
        LIMIT :limit
        """;

    public FlashSaleDTO flashSale(int limit, LocalDateTime now) {
        return jdbc.query(FLASH_SALE, thamSoTrangChu(limit, now), rs -> {
            if (!rs.next()) {
                return FlashSaleDTO.rong(now);
            }
            int id = rs.getInt("MaGiamGia");
            String name = rs.getString("TenGiamGia");
            LocalDateTime start = rs.getObject("NgayBatDau", LocalDateTime.class);
            LocalDateTime end = rs.getObject("NgayKetThuc", LocalDateTime.class);
            var phones = new ArrayList<SanPhamNoiBatDTO>();
            do {
                phones.add(THE_SAN_PHAM.mapRow(rs, phones.size()));
            } while (rs.next());
            return new FlashSaleDTO(id, name, start, end, now, phones);
        });
    }

    public List<SanPhamNoiBatDTO> moi(int limit, LocalDateTime now) {
        return jdbc.query(MOI, thamSoTrangChu(limit, now), THE_SAN_PHAM);
    }

    public List<SanPhamNoiBatDTO> banChay(int limit, LocalDateTime now) {
        return jdbc.query(BAN_CHAY, thamSoTrangChu(limit, now), THE_SAN_PHAM);
    }

    private static MapSqlParameterSource thamSoTrangChu(int limit, LocalDateTime now) {
        var params = new MapSqlParameterSource()
                .addValue("now", now).addValue("keyword", "").addValue("hang", "")
                .addValue("minPrice", null).addValue("maxPrice", null).addValue("limit", limit);
        return params;
    }

    public TrangDienThoai timKiem(String keyword, String hang, BigDecimal minPrice,
            BigDecimal maxPrice, String sort, int page, int size, LocalDateTime now) {
        String order = switch (sort) {
            case "default" -> "ds.MaSP ASC";
            case "price_asc" -> "ds.giaSauGiam ASC, ds.MaSP ASC";
            case "price_desc" -> "ds.giaSauGiam DESC, ds.MaSP ASC";
            default -> throw new IllegalArgumentException("sort phải là default, price_asc hoặc price_desc.");
        };
        var params = new MapSqlParameterSource()
                .addValue("now", now).addValue("keyword", keyword).addValue("hang", hang)
                .addValue("minPrice", minPrice).addValue("maxPrice", maxPrice)
                .addValue("size", size).addValue("offset", (long) page * size);
        long total = jdbc.queryForObject("SELECT COUNT(*) " + DANH_SACH, params, Long.class);
        long pages = (total + size - 1) / size;
        if (page >= pages) {
            return new TrangDienThoai(List.of(), page, size, total, pages);
        }
        String sql = "SELECT ds.* " + DANH_SACH + " ORDER BY " + order + " LIMIT :size OFFSET :offset";
        var content = jdbc.query(sql, params, THE_SAN_PHAM);
        return new TrangDienThoai(content, page, size, total, pages);
    }

    private static final RowMapper<SanPhamNoiBatDTO> THE_SAN_PHAM = (rs, index) -> {
            BigDecimal original = rs.getBigDecimal("giaGoc");
            BigDecimal price = rs.getBigDecimal("giaSauGiam").setScale(2, RoundingMode.HALF_UP);
            BigDecimal discount = original.subtract(price);
            BigDecimal percent = original.signum() == 0 ? BigDecimal.ZERO
                    : discount.movePointRight(2).divide(original, 0, RoundingMode.HALF_UP);
            return new SanPhamNoiBatDTO(rs.getInt("MaSP"), rs.getInt("MaPB"), rs.getString("TenSP"),
                    rs.getString("TenHang"), rs.getString("TenDanhMuc"), rs.getString("anhDaiDien"),
                    original, price, discount, percent, rs.getInt("ramGB") + "GB",
                    rs.getInt("romGB") + "GB", rs.getLong("ton"));
    };

    public record CatalogItem(SanPhamNoiBatDTO phone, LocalDateTime released,
            long sold, String screenSize, String display, String refreshRate, String chip,
            BigDecimal score, long reviews) {}

    // Giữ từng cấu hình để lọc trước khi chọn một phiên bản đại diện cho mỗi máy.
    public List<CatalogItem> catalog(LocalDateTime now) {
        String sql = """
            SELECT v.*, sp.NgayLenKe, sales.sold, specs.screenSize, specs.displayType,
                   specs.refreshRate, specs.chip, reviews.score, reviews.total
            FROM (
            """ + PHIEN_BAN + """
            ) v
            JOIN sanpham sp ON sp.MaSP=v.MaSP
            LEFT JOIN (
                SELECT pb.MaSP, SUM(ct.SoLuong) sold
                FROM chitietdonhang ct JOIN phienban pb ON pb.MaPB=ct.MaPB
                JOIN donhang dh ON dh.MaDH=ct.MaDH
                JOIN trangthaidonhang tt ON tt.MaTrangThai=dh.MaTrangThai
                WHERE tt.TenTrangThai='Đã giao' GROUP BY pb.MaSP
            ) sales ON sales.MaSP=v.MaSP
            LEFT JOIN (
                SELECT c.MaSP,
                  MAX(CASE WHEN t.TenThongSo='Kích thước màn hình' THEN c.GiaTri END) screenSize,
                  MAX(CASE WHEN t.TenThongSo='Công nghệ màn hình' THEN c.GiaTri END) displayType,
                  MAX(CASE WHEN t.TenThongSo='Tần số quét' THEN c.GiaTri END) refreshRate,
                  MAX(CASE WHEN t.TenThongSo='Chip xử lý (CPU)' THEN c.GiaTri END) chip
                FROM chitietthongso c JOIN thongsokythuat t ON c.MaThongSo=t.MaThongSo
                GROUP BY c.MaSP
            ) specs ON specs.MaSP=v.MaSP
            LEFT JOIN (
                SELECT MaSP, ROUND(AVG(SoSao),1) score, COUNT(*) total
                FROM danhgia WHERE HienThi=1 GROUP BY MaSP
            ) reviews ON reviews.MaSP=v.MaSP
            WHERE v.giaSauGiam > 0 AND (sp.NgayLenKe IS NULL OR sp.NgayLenKe <= :now)
            ORDER BY v.MaSP, (v.ton>0) DESC, (v.anhDaiDien IS NOT NULL) DESC, v.giaSauGiam, v.MaPB
            """;
        return jdbc.query(sql, thamSoTrangChu(0, now), (rs,i) -> new CatalogItem(
                THE_SAN_PHAM.mapRow(rs,i), rs.getObject("NgayLenKe", LocalDateTime.class),
                rs.getLong("sold"), rs.getString("screenSize"), rs.getString("displayType"),
                rs.getString("refreshRate"), rs.getString("chip"), rs.getBigDecimal("score"), rs.getLong("total")));
    }

}
