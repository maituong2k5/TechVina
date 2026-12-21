package com.phoneshop.dto;

import java.util.List;

public record TrangDienThoai(List<SanPhamNoiBatDTO> content, int page, int size,
        long totalElements, long totalPages) {
}