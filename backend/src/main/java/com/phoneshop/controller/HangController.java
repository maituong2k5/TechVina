package com.phoneshop.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phoneshop.dto.HangDTO;
import com.phoneshop.repository.HangRepository;

@RestController
public class HangController {
    private final HangRepository repository;

    public HangController(HangRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/hang/active")
    public List<HangDTO> layHangHoatDong() {
        return repository.layHangHoatDong();
    }
}
