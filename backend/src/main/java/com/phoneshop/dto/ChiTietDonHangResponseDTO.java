
package com.phoneshop.dto;

import java.math.BigDecimal;

/**
 * DTO hiển thị một sản phẩm trong chi tiết đơn hàng.
 */
public class ChiTietDonHangResponseDTO {

	private Integer maPB;
	private String tenSanPham;
	private Integer soLuong;
	private BigDecimal donGia;
	private BigDecimal thanhTien;

	public ChiTietDonHangResponseDTO(Integer maPB, String tenSanPham, Integer soLuong, BigDecimal donGia,
			BigDecimal thanhTien) {

		this.maPB = maPB;
		this.tenSanPham = tenSanPham;
		this.soLuong = soLuong;
		this.donGia = donGia;
		this.thanhTien = thanhTien;
	}

	public Integer getMaPB() {
		return maPB;
	}

	public String getTenSanPham() {
		return tenSanPham;
	}

	public Integer getSoLuong() {
		return soLuong;
	}

	public BigDecimal getDonGia() {
		return donGia;
	}

	public BigDecimal getThanhTien() {
		return thanhTien;
	}
}
