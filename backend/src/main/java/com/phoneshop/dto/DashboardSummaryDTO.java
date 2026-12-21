package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO thống kê tổng quan Dashboard dành cho ADMIN và STAFF.
 */
public record DashboardSummaryDTO(

		// Khoảng thời gian thống kê.
		LocalDate tuNgay, LocalDate denNgay,

		// Doanh thu và đơn hàng trong khoảng thời gian.
		BigDecimal doanhThu, Long tongDonHang, Long donHangDaGiao, Long donHangDaHuy,

		// Số lượng khách hàng hiện tại.
		Long tongKhachHang, Long khachHangHoatDong,

		// Số lượng sản phẩm hiện tại.
		Long tongSanPham, Long sanPhamHoatDong,

		// Số lượng phiên bản và tồn kho hiện tại.
		Long tongPhienBan, Long tongSoLuongTon, Long soPhienBanTonThap,

		// Ngưỡng cảnh báo tồn kho thấp.
		Integer nguongTonThap

) {
}