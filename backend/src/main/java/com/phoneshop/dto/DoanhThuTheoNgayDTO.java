package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO thống kê doanh thu theo từng ngày.
 */
public record DoanhThuTheoNgayDTO(

		// Ngày ghi nhận thanh toán.
		LocalDate ngay,

		// Tổng doanh thu trong ngày.
		BigDecimal doanhThu,

		// Số đơn hàng đã giao và đã thanh toán.
		Long soDonHangDaThanhToan

) {
}