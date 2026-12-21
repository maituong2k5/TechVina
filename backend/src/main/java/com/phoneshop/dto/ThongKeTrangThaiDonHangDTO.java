package com.phoneshop.dto;

/**
 * DTO thống kê số lượng đơn hàng theo trạng thái.
 */
public record ThongKeTrangThaiDonHangDTO(

		// Mã trạng thái đơn hàng.
		Integer maTrangThai,

		// Tên trạng thái đơn hàng.
		String tenTrangThai,

		// Số lượng đơn hàng thuộc trạng thái này.
		Long soLuong

) {
}