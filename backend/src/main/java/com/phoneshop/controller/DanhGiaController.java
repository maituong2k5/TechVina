package com.phoneshop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.ThongKeDanhGiaDTO;
import com.phoneshop.repository.DanhGiaRepository;

@RestController
public class DanhGiaController {
    private final DanhGiaRepository repository;

    public DanhGiaController(DanhGiaRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/danh-gia/{maSP}/thong-ke")
    public ThongKeDanhGiaDTO thongKe(@PathVariable int maSP) {
        if (maSP <= 0) {
            throw new IllegalArgumentException("Mã sản phẩm phải lớn hơn 0.");
        }
        return repository.thongKe(maSP).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm."));
    }
}
