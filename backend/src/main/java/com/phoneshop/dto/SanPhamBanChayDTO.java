package com.phoneshop.dto;

import java.math.BigDecimal;

/**
 * DTO thống kê sản phẩm bán chạy.
 */
public record SanPhamBanChayDTO(

		// Mã sản phẩm.
		Integer maSP,

		// Tên sản phẩm.
		String tenSP,

		// Tổng số lượng đã bán của tất cả phiên bản.
		Long soLuongDaBan,

		// Doanh thu từ sản phẩm.
		BigDecimal doanhThu

) {
}