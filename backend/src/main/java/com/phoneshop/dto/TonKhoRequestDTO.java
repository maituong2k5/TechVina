
package com.phoneshop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO tiếp nhận yêu cầu thiết lập tồn kho cho một phiên bản sản phẩm tại một
 * kho hàng.
 */
public class TonKhoRequestDTO {

	// Mã kho hàng
	@NotNull(message = "Mã kho không được để trống")
	@Positive(message = "Mã kho phải lớn hơn 0")
	private Integer maKho;

	// Mã phiên bản sản phẩm
	@NotNull(message = "Mã phiên bản không được để trống")
	@Positive(message = "Mã phiên bản phải lớn hơn 0")
	private Integer maPB;

	// Số lượng tồn kho ban đầu
	@NotNull(message = "Số lượng tồn không được để trống")
	@Min(value = 0, message = "Số lượng tồn không được âm")
	private Integer soLuongTon;

	// Constructor không tham số
	public TonKhoRequestDTO() {
	}

	public Integer getMaKho() {
		return maKho;
	}

	public void setMaKho(Integer maKho) {
		this.maKho = maKho;
	}

	public Integer getMaPB() {
		return maPB;
	}

	public void setMaPB(Integer maPB) {
		this.maPB = maPB;
	}

	public Integer getSoLuongTon() {
		return soLuongTon;
	}

	public void setSoLuongTon(Integer soLuongTon) {
		this.soLuongTon = soLuongTon;
	}
}
