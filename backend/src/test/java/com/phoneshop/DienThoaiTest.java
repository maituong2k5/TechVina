package com.phoneshop;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.phoneshop.controller.catalog.DienThoaiController;
import com.phoneshop.exception.GlobalExceptionHandler;
import com.phoneshop.repository.DienThoaiRepository;
import com.phoneshop.service.DienThoaiService;

class DienThoaiTest {
    private MockMvc mvc;
    private JdbcTemplate db;

    @BeforeEach
    void setup() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:catalog;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        db = new JdbcTemplate(source);
        db.execute("""
            DROP ALL OBJECTS;
            CREATE TABLE trangthaidonhang(MaTrangThai INT, TenTrangThai VARCHAR);
            CREATE TABLE donhang(MaDH INT, MaTrangThai INT);
            CREATE TABLE chitietdonhang(MaDH INT, MaPB INT, SoLuong INT);
            INSERT INTO trangthaidonhang VALUES(4,'Đang giao'),(5,'Đã giao'),(6,'Đã hủy');
            INSERT INTO donhang VALUES(1,5),(2,5),(3,4),(4,6);
            CREATE TABLE hang(MaHang INT, TenHang VARCHAR, TrangThai INT);
            CREATE TABLE danhmuc(MaDanhMuc INT, TenDanhMuc VARCHAR, TrangThai INT);
            CREATE TABLE sanpham(MaSP INT, TenSP VARCHAR, MaHang INT, MaDanhMuc INT, TrangThai INT);
            CREATE TABLE phienban(MaPB INT, MaSP INT, MaCHDL INT);
            CREATE TABLE cauhinhdungluong(MaCHDL INT, MaRam INT, MaRom INT);
            CREATE TABLE ram(MaRam INT, DungLuong INT);
            CREATE TABLE rom(MaRom INT, DungLuong INT);
            CREATE TABLE tonkho(MaPB INT, SoLuongTon INT);
            CREATE TABLE anh(MaAnh INT, MaPB INT, ThuTuHienThi INT, DuongDanAnh VARCHAR);
            CREATE TABLE lichsugia(MaLSG INT, MaPB INT, Gia DECIMAL(15,2), NgayBatDau TIMESTAMP, NgayKetThuc TIMESTAMP);
            CREATE TABLE giamgia(MaGiamGia INT, LoaiGiamGia VARCHAR, GiaTriGiam DECIMAL(15,2),
                TrangThai INT, NgayBatDau TIMESTAMP, NgayKetThuc TIMESTAMP);
            CREATE TABLE chitietgiamgia(MaGiamGia INT, MaPB INT, GiaTriGiamRieng DECIMAL(15,2));
            INSERT INTO hang VALUES(1,'Apple',1),(2,'Xiaomi',1);
            INSERT INTO danhmuc VALUES(1,'Điện thoại',1),(2,'Laptop',1);
            INSERT INTO sanpham VALUES(1,'iPhone',1,1,1),(2,'Redmi',2,1,1),(3,'Hidden',1,1,0),(4,'Mac',1,2,1);
            ALTER TABLE sanpham ADD COLUMN NgayLenKe DATETIME NULL DEFAULT NULL;
            INSERT INTO phienban VALUES(11,1,1),(12,1,1),(21,2,1),(31,3,1),(41,4,1);
            INSERT INTO cauhinhdungluong VALUES(1,1,1);
            INSERT INTO ram VALUES(1,8);
            INSERT INTO rom VALUES(1,256);
            INSERT INTO tonkho VALUES(12,3),(12,2),(21,1);
            INSERT INTO anh VALUES(1,11,1,'a'),(2,12,2,'b'),(3,12,1,'c'),(4,21,1,'d'),(5,31,1,'e'),(6,41,1,'f');
            INSERT INTO lichsugia SELECT MaPB, MaPB, 500, '2020-01-01', NULL FROM phienban;
            UPDATE lichsugia SET Gia=1000 WHERE MaPB=12;
            INSERT INTO giamgia VALUES(1,'FIXED',120,1,'2020-01-01','2100-01-01'),
                (2,'PERCENT',10,1,'2020-01-01','2100-01-01'),(3,'FIXED',999,1,'2020-01-01','2021-01-01');
            ALTER TABLE giamgia ADD COLUMN TenGiamGia VARCHAR DEFAULT 'Sale';
            ALTER TABLE giamgia ADD COLUMN FlashSale TINYINT NOT NULL DEFAULT 0;
            INSERT INTO chitietgiamgia VALUES(1,12,NULL),(2,12,20),(3,12,NULL);
            """);
        var repo = new DienThoaiRepository(new NamedParameterJdbcTemplate(source));
        mvc = MockMvcBuilders.standaloneSetup(new DienThoaiController(new DienThoaiService(repo)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void selectsOneInStockVariantAndBestActiveDiscount() throws Exception {
        mvc.perform(get("/api/san-pham")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].maPB").value(12))
            .andExpect(jsonPath("$.content[0].anhDaiDien").value("c"))
            .andExpect(jsonPath("$.content[0].giaSauGiam").value(800.0))
            .andExpect(jsonPath("$.content[0].phanTramGiam").value(20))
            .andExpect(jsonPath("$.content[0].soLuongTon").value(5));
    }

    @Test
    void filtersBeforeChoosingVariant() throws Exception {
        mvc.perform(get("/api/san-pham?keyword=PHONE&hang=apple&minPrice=500&maxPrice=500"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].maPB").value(11))
            .andExpect(jsonPath("$.content[0].soLuongTon").value(0));
        mvc.perform(get("/api/san-pham?minPrice=800&maxPrice=800"))
            .andExpect(jsonPath("$.content[0].maPB").value(12));
    }

    @Test
    void sortsAndPaginates() throws Exception {
        mvc.perform(get("/api/san-pham?sort=price_asc&size=1"))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.content[0].maSP").value(2));
        mvc.perform(get("/api/san-pham?sort=price_desc&size=1&page=1"))
            .andExpect(jsonPath("$.content[0].maSP").value(2));
        mvc.perform(get("/api/san-pham?page=3&size=1"))
            .andExpect(jsonPath("$.content").isEmpty()).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void ignoresMissingImagesAndFuturePrices() throws Exception {
        db.update("DELETE FROM anh WHERE MaPB=21");
        db.update("UPDATE lichsugia SET NgayBatDau='2100-01-01' WHERE MaPB IN (11,12)");
        mvc.perform(get("/api/san-pham")).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void ranksDeliveredQuantitiesAcrossVariants() throws Exception {
        db.update("INSERT INTO chitietdonhang VALUES (1,11,3),(2,12,4),(1,21,6),"
                + "(3,21,100),(4,21,150),(1,31,50),(1,41,60)");
        mvc.perform(get("/api/san-pham/ban-chay")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].maSP").value(1))
            .andExpect(jsonPath("$[0].maPB").value(12))
            .andExpect(jsonPath("$[0].giaSauGiam").value(800.0))
            .andExpect(jsonPath("$[1].maSP").value(2));
        db.update("INSERT INTO chitietdonhang VALUES(2,21,2)");
        mvc.perform(get("/api/san-pham/ban-chay?limit=1"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].maSP").value(2));
    }

    @Test
    void excludesUnsoldPhonesAndBreaksTiesById() throws Exception {
        db.update("INSERT INTO chitietdonhang VALUES (3,11,4),(4,21,1)");
        mvc.perform(get("/api/san-pham/ban-chay")).andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
        db.update("INSERT INTO chitietdonhang VALUES (1,21,2),(2,11,2)");
        mvc.perform(get("/api/san-pham/ban-chay?limit=1"))
            .andExpect(jsonPath("$[0].maSP").value(1));
    }

    @Test
    void rejectsInvalidBestSellerLimits() throws Exception {
        for (String limit : new String[]{"0", "-1", "101", "abc"}) {
            mvc.perform(get("/api/san-pham/ban-chay").param("limit", limit))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void newestPhonesUseReleaseDatesAndOneRepresentativeVariant() throws Exception {
        db.update("UPDATE sanpham SET NgayLenKe='2023-01-01'");
        db.update("UPDATE sanpham SET NgayLenKe='2024-01-01' WHERE MaSP=1");
        mvc.perform(get("/api/san-pham/moi")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].maSP").value(1))
            .andExpect(jsonPath("$[0].maPB").value(12))
            .andExpect(jsonPath("$[0].giaSauGiam").value(800.0))
            .andExpect(jsonPath("$[1].maSP").value(2));
        db.update("UPDATE sanpham SET NgayLenKe='2024-01-01' WHERE MaSP=2");
        mvc.perform(get("/api/san-pham/moi?limit=1"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].maSP").value(2));
    }

    @Test
    void newestPhonesSkipUnknownAndFutureDates() throws Exception {
        db.update("UPDATE sanpham SET NgayLenKe='2100-01-01' WHERE MaSP=2");
        mvc.perform(get("/api/san-pham/moi")).andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void rejectsInvalidNewPhoneLimits() throws Exception {
        for (String limit : new String[]{"0", "-1", "101", "abc"}) {
            mvc.perform(get("/api/san-pham/moi").param("limit", limit))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void flashSaleSkipsOrdinaryExpiredDisabledAndFutureCampaigns() throws Exception {
        db.update("UPDATE giamgia SET FlashSale=1 WHERE MaGiamGia=3");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(status().isOk())
            .andExpect(jsonPath("$.sanPham").isEmpty())
            .andExpect(jsonPath("$.thoiGianMayChu").exists());
        db.update("UPDATE giamgia SET FlashSale=1, TrangThai=0 WHERE MaGiamGia=2");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(jsonPath("$.sanPham").isEmpty());
        db.update("UPDATE giamgia SET TrangThai=1, NgayBatDau='2099-01-01' WHERE MaGiamGia=2");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(jsonPath("$.sanPham").isEmpty());
    }

    @Test
    void flashSaleMatchesWinningDiscountAndRequiresStock() throws Exception {
        db.update("UPDATE giamgia SET FlashSale=1 WHERE MaGiamGia=1");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(jsonPath("$.sanPham").isEmpty());
        db.update("UPDATE giamgia SET FlashSale=1 WHERE MaGiamGia=2");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(status().isOk())
            .andExpect(jsonPath("$.maGiamGia").value(2))
            .andExpect(jsonPath("$.ngayKetThuc").exists())
            .andExpect(jsonPath("$.sanPham[0].giaSauGiam").value(800.0))
            .andExpect(jsonPath("$.sanPham[0].maPB").value(12));
        db.update("UPDATE tonkho SET SoLuongTon=0 WHERE MaPB=12");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(jsonPath("$.sanPham").isEmpty());
    }

    @Test
    void flashSalePicksOneCampaignAndOneVariantPerPhone() throws Exception {
        db.update("UPDATE giamgia SET FlashSale=1, NgayKetThuc='2090-01-01' WHERE MaGiamGia=1");
        db.update("UPDATE giamgia SET FlashSale=1 WHERE MaGiamGia=2");
        db.update("INSERT INTO chitietgiamgia VALUES (1,21,NULL),(1,11,NULL)");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(jsonPath("$.maGiamGia").value(1))
            .andExpect(jsonPath("$.sanPham.length()").value(1))
            .andExpect(jsonPath("$.sanPham[0].giaSauGiam").value(380.0));
        db.update("INSERT INTO tonkho VALUES (11,2)");
        db.update("UPDATE chitietgiamgia SET GiaTriGiamRieng=250 WHERE MaGiamGia=1 AND MaPB=12");
        mvc.perform(get("/api/san-pham/flash-sale")).andExpect(jsonPath("$.sanPham.length()").value(2))
            .andExpect(jsonPath("$.sanPham[0].maPB").value(11));
        mvc.perform(get("/api/san-pham/flash-sale?limit=1")).andExpect(jsonPath("$.sanPham.length()").value(1));
        mvc.perform(get("/api/san-pham/flash-sale?limit=0")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidFilters() throws Exception {
        for (String query : new String[]{"page=-1","size=101","size=0","minPrice=-1",
                "minPrice=20&maxPrice=10","sort=other","page=abc"}) {
            mvc.perform(get("/api/san-pham?" + query)).andExpect(status().isBadRequest());
        }
    }
}