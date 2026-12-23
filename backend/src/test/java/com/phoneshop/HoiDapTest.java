package com.phoneshop;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import com.phoneshop.repository.HoiDapRepository;

class HoiDapTest {
    @Test
    void questionsAndReplies() throws Exception {
        var db = new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:qa;MODE=MySQL;DB_CLOSE_DELAY=-1","sa",""));
        db.execute("CREATE TABLE sanpham(MaSP INT PRIMARY KEY,TrangThai INT)");
        db.execute("CREATE TABLE khachhang(MaKH INT PRIMARY KEY,HoTen VARCHAR(30),CognitoSub VARCHAR(36),TrangThai INT)");
        db.execute("CREATE TABLE nhanvien(MaNhanVien INT PRIMARY KEY,CognitoSub VARCHAR(36),TrangThai INT)");
        db.execute(Files.readString(Path.of("../database/migrations/V6__create_hoidap.sql")));
        db.update("INSERT INTO sanpham VALUES(1,1),(2,1),(3,0)");
        db.update("INSERT INTO khachhang VALUES(1,'An','customer',1),(2,'B','inactive',0)");
        db.update("INSERT INTO nhanvien VALUES(1,'staff',1)");
        var repo = new HoiDapRepository(db);
        assertThrows(AccessDeniedException.class, () -> repo.publish(1,null,"inactive",false,"?"));
        assertThrows(AccessDeniedException.class, () -> repo.publish(1,null,"staff",true,"?"));
        assertThrows(ResponseStatusException.class, () -> repo.publish(3,null,"customer",false,"?"));
        repo.publish(1,null,"customer",false,"Question");
        long root = repo.list(1,Long.MAX_VALUE).items().getFirst().question().id();
        assertThrows(ResponseStatusException.class, () -> repo.publish(2,root,"customer",false,"?"));
        assertThrows(AccessDeniedException.class, () -> repo.publish(1,root,"customer",true,"?"));
        repo.publish(1,root,"staff",true,"Answer");
        repo.publish(1,root,"customer",false,"Thanks");
        var answers = repo.list(1,Long.MAX_VALUE).items().getFirst().replies();
        assertEquals("TechVina",answers.getFirst().hoTen());
        assertEquals("An",answers.getLast().hoTen());
        assertThrows(ResponseStatusException.class, () -> repo.publish(1,answers.getFirst().id(),"customer",false,"?"));
        repo.publish(1,null,"customer",false,"2");
        repo.publish(1,null,"customer",false,"3");
        var page = repo.list(1,Long.MAX_VALUE);
        assertTrue(page.hasMore());
        assertEquals(2,page.items().size());
        assertEquals(1,repo.list(1,page.items().getLast().question().id()).items().size());
        db.update("UPDATE hoidap SET HienThi=0 WHERE MaHoiDap=?",root);
        assertFalse(repo.list(1,Long.MAX_VALUE).hasMore());
        assertThrows(ResponseStatusException.class, () -> repo.publish(1,root,"staff",true,"?"));
    }
}