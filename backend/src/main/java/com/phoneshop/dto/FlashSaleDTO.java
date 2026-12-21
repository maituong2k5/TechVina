package com.phoneshop.dto;

import java.time.LocalDateTime;
import java.util.List;

public record FlashSaleDTO(Integer maGiamGia, String tenGiamGia, LocalDateTime ngayBatDau,
        LocalDateTime ngayKetThuc, LocalDateTime thoiGianMayChu, List<SanPhamNoiBatDTO> sanPham) {

    public static FlashSaleDTO rong(LocalDateTime now) {
        return new FlashSaleDTO(null, null, null, null, now, List.of());
    }
}
