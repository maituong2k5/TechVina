
package com.phoneshop.dto;

/**
 * DTO nhận thông tin một phiên bản sản phẩm trong yêu cầu đặt hàng của khách
 * hàng.
 */
public class ChiTietDatHangRequestDTO {

	// Mã phiên bản sản phẩm cần mua.
	private Integer maPB;

	// Số lượng khách hàng muốn mua.
	private Integer soLuong;

	public ChiTietDatHangRequestDTO() {
	}

	public Integer getMaPB() {
		return maPB;
	}

	public void setMaPB(Integer maPB) {
		this.maPB = maPB;
	}

	public Integer getSoLuong() {
		return soLuong;
	}

	public void setSoLuong(Integer soLuong) {
		this.soLuong = soLuong;
	}
}
