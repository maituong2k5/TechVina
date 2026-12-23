package com.phoneshop.controller.catalog;

import java.math.BigDecimal;
import java.util.List;
import com.phoneshop.dto.SanPhamNoiBatDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.FlashSaleDTO;
import com.phoneshop.dto.TrangDienThoai;
import com.phoneshop.service.DienThoaiService;

@RestController
public class DienThoaiController {
    private final DienThoaiService service;

    public DienThoaiController(DienThoaiService service) {
        this.service = service;
    }

    @GetMapping("/api/san-pham/flash-sale")
    public FlashSaleDTO flashSale(@RequestParam(defaultValue = "10") int limit) {
        return service.flashSale(limit);
    }

    @GetMapping("/api/san-pham/moi")
    public List<SanPhamNoiBatDTO> moi(@RequestParam(defaultValue = "10") int limit) {
        return service.moi(limit);
    }

    @GetMapping("/api/san-pham/ban-chay")
    public List<SanPhamNoiBatDTO> banChay(@RequestParam(defaultValue = "10") int limit) {
        return service.banChay(limit);
    }

    @GetMapping("/api/san-pham")
    public TrangDienThoai danhSach(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String hang,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "default") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.timKiem(keyword.strip(), hang.strip(), minPrice, maxPrice, sort, page, size);
    }

    @GetMapping("/api/san-pham/danh-sach")
    public List<com.phoneshop.repository.DienThoaiRepository.CatalogItem> catalog() {
        return service.catalog();
    }

}
