package com.phoneshop;

import java.util.List;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpMethod;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.phoneshop.controller.community.DanhGiaController;
import com.phoneshop.exception.GlobalExceptionHandler;
import com.phoneshop.repository.DanhGiaRepository;

class DanhGiaTest {
    private JdbcTemplate db;
    private MockMvc mvc;
    private static final String URL = "/api/danh-gia/{maSP}/thong-ke";

    @BeforeEach
    void setup() throws Exception {
        db = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:reviews;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", ""));
        db.execute("CREATE TABLE sanpham(MaSP INT PRIMARY KEY, TrangThai INT)");
        db.execute("CREATE TABLE khachhang(MaKH INT PRIMARY KEY)");
        db.execute(Files.readString(Path.of("../database/migrations/V5__create_danhgia.sql")));
        db.execute(Files.readString(Path.of("../database/migrations/V8__review_photos_votes.sql")));
        db.update("INSERT INTO sanpham VALUES (1,1),(2,1),(3,0)");
        db.update("INSERT INTO khachhang VALUES (1),(2),(3),(4)");
        mvc = MockMvcBuilders.standaloneSetup(new DanhGiaController(new DanhGiaRepository(db)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @AfterEach
    void clear() {
        db.execute("DROP ALL OBJECTS");
    }

    @Test
    void countsOnlyVisibleReviewsOfRequestedProduct() throws Exception {
        db.update("INSERT INTO danhgia(MaSP,MaKH,SoSao,HienThi) VALUES "
                + "(1,1,5,1),(1,2,5,1),(1,3,4,1),(1,4,1,0),(2,1,1,1)");
        mvc.perform(get(URL, 1)).andExpect(status().isOk())
            .andExpect(jsonPath("$.maSP").value(1))
            .andExpect(jsonPath("$.diemTrungBinh").value(4.7))
            .andExpect(jsonPath("$.soLuotDanhGia").value(3));
    }

    @Test
    void missingAndUnpublishedReviewsHaveNoAverage() throws Exception {
        db.update("INSERT INTO danhgia(MaSP,MaKH,SoSao) VALUES (1,1,5)");
        for (int id : new int[]{1, 2}) {
            mvc.perform(get(URL, id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.diemTrungBinh").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.soLuotDanhGia").value(0));
        }
    }

    @Test
    void rejectsInvalidIdsAndHidesInactiveProducts() throws Exception {
        mvc.perform(get(URL, 0)).andExpect(status().isBadRequest());
        mvc.perform(get(URL, "abc")).andExpect(status().isBadRequest());
        mvc.perform(get(URL, 3)).andExpect(status().isNotFound());
        mvc.perform(get(URL, 999)).andExpect(status().isNotFound());
    }

    @Test
    void enforcesRatingRangeAndOneReviewPerCustomerAndProduct() {
        String sql = "INSERT INTO danhgia(MaSP,MaKH,SoSao) VALUES (1,1,?)";
        for (int stars : new int[]{0,6}) {
            assertThrows(DataIntegrityViolationException.class, () -> db.update(sql, stars));
        }
        db.update(sql, 5);
        assertThrows(DataIntegrityViolationException.class, () -> db.update(sql, 4));
    }

    @Test
    void onlyActiveCustomersCanPublishAndUpdatesRespectVisibility() throws Exception {
        db.execute("ALTER TABLE khachhang ADD HoTen VARCHAR(30) DEFAULT 'An'");
        db.execute("ALTER TABLE khachhang ADD CognitoSub VARCHAR(36)");
        db.execute("ALTER TABLE khachhang ADD TrangThai INT DEFAULT 1");
        db.update("UPDATE khachhang SET CognitoSub='subject' WHERE MaKH=1");
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test")
                .header("alg","test").subject("subject").build();
        var principal = new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        String path = "/api/danh-gia/1";
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(path)
                .contentType("application/json").content("{\"soSao\":5,\"noiDung\":\"Great\"}");
        mvc.perform(request).andExpect(status().isUnauthorized());
        mvc.perform(request.principal(principal)).andExpect(status().isOk());
        mvc.perform(get(path)).andExpect(jsonPath("$.items[0].hoTen").value("An"))
                .andExpect(jsonPath("$.counts[0]").value(1));
        mvc.perform(request.content("{\"soSao\":4,\"noiDung\":\"Good\"}")).andExpect(status().isOk());
        mvc.perform(get(path+"?stars=4")).andExpect(jsonPath("$.items[0].noiDung").value("Good"))
                .andExpect(jsonPath("$.counts[0]").value(0));
        db.update("UPDATE danhgia SET HienThi=0");
        mvc.perform(request).andExpect(jsonPath("$.hienThi").value(false));
        mvc.perform(get(path)).andExpect(jsonPath("$.items").isEmpty());
        db.update("UPDATE khachhang SET TrangThai=0");
        mvc.perform(request).andExpect(status().isForbidden());
        mvc.perform(request.content("{\"soSao\":6,\"noiDung\":\" \"}")).andExpect(status().isBadRequest());
    }


    @Test
    void photosAndHelpfulVotesRespectIdentityAndVisibility() throws Exception {
        db.execute("ALTER TABLE khachhang ADD HoTen VARCHAR(30) DEFAULT 'An'");
        db.execute("ALTER TABLE khachhang ADD CognitoSub VARCHAR(36)");
        db.execute("ALTER TABLE khachhang ADD TrangThai INT DEFAULT 1");
        db.update("UPDATE khachhang SET CognitoSub='subject' WHERE MaKH=1");
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test")
                .header("alg","test").subject("subject").build();
        var user = new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(
                jwt,List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        String path = "/api/danh-gia/1";
        var review = new MockMultipartFile("review","review.json","application/json",
                "{\"soSao\":5,\"noiDung\":\"Good\"}".getBytes());
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(10,10,1),"png",bytes);
        var photo = new MockMultipartFile("photos","photo.png","image/png",bytes.toByteArray());
        var bad = new MockMultipartFile("photos","bad.png","image/png",new byte[]{1,2});
        mvc.perform(multipart(HttpMethod.PUT,path).file(review).file(bad).principal(user))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(multipart(HttpMethod.PUT,path).file(review).file(photo).file(photo).file(photo)
                .file(photo).file(photo).principal(user)).andExpect(status().isBadRequest());
        mvc.perform(multipart(HttpMethod.PUT,path).file(review).file(photo).principal(user)).andExpect(status().isOk());
        mvc.perform(get(path+"?photos=true")).andExpect(jsonPath("$.withImages").value(1))
                .andExpect(jsonPath("$.items[0].anh[0]").value(1));
        mvc.perform(get("/api/danh-gia/anh/1")).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));
        String vote = path+"/huu-ich?helpful=";
        mvc.perform(put(vote+"true")).andExpect(status().isUnauthorized());
        for (int i=0;i<2;i++) mvc.perform(put(vote+"true").principal(user))
                .andExpect(jsonPath("$.soLuot").value(1));
        mvc.perform(get(path).principal(user)).andExpect(jsonPath("$.items[0].huuIch.daChon").value(true));
        mvc.perform(get(path)).andExpect(jsonPath("$.items[0].huuIch.daChon").value(false));
        mvc.perform(put(vote+"false").principal(user)).andExpect(jsonPath("$.soLuot").value(0));
        db.update("UPDATE danhgia SET HienThi=0");
        mvc.perform(get("/api/danh-gia/anh/1")).andExpect(status().isNotFound());
        mvc.perform(put(vote+"true").principal(user)).andExpect(status().isNotFound());
        db.update("UPDATE danhgia SET HienThi=1");
        mvc.perform(multipart(HttpMethod.PUT,path).file(review).principal(user)).andExpect(status().isOk());
        mvc.perform(get(path+"?photos=true")).andExpect(jsonPath("$.items").isEmpty());
    }

}