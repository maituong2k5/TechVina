package com.phoneshop;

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

import com.phoneshop.controller.DanhGiaController;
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
}
