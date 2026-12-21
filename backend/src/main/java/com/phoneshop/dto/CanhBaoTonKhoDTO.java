package com.phoneshop.dto;

/**
 * DTO cảnh báo tồn kho thấp của phiên bản sản phẩm.
 */
public record CanhBaoTonKhoDTO(

		// Mã phiên bản sản phẩm.
		Integer maPB,

		// Mã sản phẩm.
		Integer maSP,

		// Tên sản phẩm.
		String tenSP,

		// Mã SKU của phiên bản.
		String sku,

		// Tổng số lượng tồn tại tất cả các kho.
		Long tongSoLuongTon,

		// Trạng thái tồn kho.
		String trangThaiTonKho

) {
}