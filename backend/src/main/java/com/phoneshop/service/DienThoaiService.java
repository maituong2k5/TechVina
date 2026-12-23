package com.phoneshop.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.phoneshop.dto.SanPhamNoiBatDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.dto.FlashSaleDTO;
import com.phoneshop.dto.TrangDienThoai;
import com.phoneshop.repository.DienThoaiRepository;

@Service
public class DienThoaiService {
    private final DienThoaiRepository repository;

    public DienThoaiService(DienThoaiRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public FlashSaleDTO flashSale(int limit) {
        kiemTraGioiHan(limit);
        return repository.flashSale(limit, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<SanPhamNoiBatDTO> moi(int limit) {
        kiemTraGioiHan(limit);
        return repository.moi(limit, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<SanPhamNoiBatDTO> banChay(int limit) {
        kiemTraGioiHan(limit);
        return repository.banChay(limit, LocalDateTime.now());
    }

    private static void kiemTraGioiHan(int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("limit phải từ 1 đến 100.");
        }
    }

    @Transactional(readOnly = true)
    public TrangDienThoai timKiem(String keyword, String hang, BigDecimal minPrice,
            BigDecimal maxPrice, String sort, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page phải từ 0, size từ 1 đến 100.");
        }
        if (keyword.length() > 150 || hang.length() > 100) {
            throw new IllegalArgumentException("Từ khóa hoặc tên hãng quá dài.");
        }
        if ((minPrice != null && minPrice.signum() < 0)
                || (maxPrice != null && maxPrice.signum() < 0)
                || (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0)) {
            throw new IllegalArgumentException("Khoảng giá không hợp lệ.");
        }
        return repository.timKiem(keyword, hang, minPrice, maxPrice, sort, page, size, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<DienThoaiRepository.CatalogItem> catalog() {
        return repository.catalog(LocalDateTime.now());
    }

}
