package com.phoneshop;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.phoneshop.controller.catalog.HangController;
import com.phoneshop.repository.HangCongKhaiRepository;

class HangTest {
    private JdbcTemplate db;
    private MockMvc mvc;
    private org.springframework.jdbc.datasource.embedded.EmbeddedDatabase source;

    @BeforeEach
    void setup() {
        source = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        db = new JdbcTemplate(source);
        db.execute("CREATE TABLE hang(MaHang INT PRIMARY KEY, TenHang VARCHAR(50), TrangThai INT)");
        mvc = MockMvcBuilders.standaloneSetup(new HangController(new HangCongKhaiRepository(db))).build();
    }

    @org.junit.jupiter.api.AfterEach
    void close() {
        source.shutdown();
    }

    @Test
    void returnsOnlyActiveBrandsInNameOrder() throws Exception {
        db.update("INSERT INTO hang VALUES (1,'Xiaomi',1),(2,'Samsung',0),(3,'Apple',1)");
        mvc.perform(get("/api/hang/active"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].maHang").value(3))
            .andExpect(jsonPath("$[0].tenHang").value("Apple"))
            .andExpect(jsonPath("$[1].tenHang").value("Xiaomi"))
            .andExpect(jsonPath("$[0].trangThai").doesNotExist());
    }

    @Test
    void returnsEmptyArrayWhenNoBrandIsActive() throws Exception {
        db.update("INSERT INTO hang VALUES (1,'Xiaomi',0)");
        mvc.perform(get("/api/hang/active")).andExpect(status().isOk()).andExpect(content().string("[]"));
    }
}
