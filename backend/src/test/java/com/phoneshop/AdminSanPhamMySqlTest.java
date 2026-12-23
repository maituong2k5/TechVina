package com.phoneshop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "TECHVINA_MYSQL_TEST", matches = "true")
class AdminSanPhamMySqlTest {
    private static final String PRODUCTS = "/api/nhan-vien/products";
    @Autowired MockMvc mvc;

    @Test
    void restrictProductAccess() throws Exception {
        mvc.perform(get(PRODUCTS)).andExpect(status().isUnauthorized());
        mvc.perform(get(PRODUCTS).with(user("buyer").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/categories").with(user("staff").roles("STAFF")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminSearchAndPagination() throws Exception {
        mvc.perform(get(PRODUCTS).param("keyword", " Xiaomi ").param("size", "2")
                .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.size").value(2));
    }

    @Test
    void staffCanListProductsAndBrands() throws Exception {
        mvc.perform(get(PRODUCTS).with(user("staff").roles("STAFF")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/nhan-vien/lookups/brands").with(user("staff").roles("STAFF")))
                .andExpect(status().isOk());
    }

    @Test
    void rejectInvalidPageSize() throws Exception {
        mvc.perform(get(PRODUCTS).param("size", "101").with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void imagePermissions() throws Exception {
        var url = "/api/nhan-vien/variants/1/images";
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(url))
                .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(url)
                .with(user("buyer").roles("CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/product-images/missing.png")).andExpect(status().isNotFound());
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate db;

    @Test
    void specificationPermissions() throws Exception {
        Integer id = db.queryForObject("SELECT MIN(MaSP) FROM sanpham", Integer.class);
        org.junit.jupiter.api.Assertions.assertNotNull(id);
        String url = PRODUCTS + "/" + id + "/specifications";
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).with(user("buyer").roles("CUSTOMER"))).andExpect(status().isForbidden());
        for (String role : new String[]{"ADMIN", "STAFF"}) {
            mvc.perform(get(url).with(user("tester").roles(role))).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].danhSachThongSo[0].maThongSo").isNumber());
        }
    }
}