package com.phoneshop.controller.catalog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phoneshop.dto.HangDTO;
import com.phoneshop.repository.HangCongKhaiRepository;

@RestController
public class HangController {
    private final HangCongKhaiRepository repository;

    public HangController(HangCongKhaiRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/hang/active")
    public List<HangDTO> layHangHoatDong() {
        return repository.layHangHoatDong();
    }
}
