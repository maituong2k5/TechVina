
package com.phoneshop.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO tiếp nhận yêu cầu nhập thêm hàng vào kho.
 */
public class NhapKhoRequestDTO {

	// Số lượng sản phẩm cần nhập thêm
	@NotNull(message = "Số lượng nhập không được để trống")
	@Positive(message = "Số lượng nhập phải lớn hơn 0")
	private Integer soLuongNhap;

	// Constructor không tham số
	public NhapKhoRequestDTO() {
	}

	public Integer getSoLuongNhap() {
		return soLuongNhap;
	}

	public void setSoLuongNhap(Integer soLuongNhap) {
		this.soLuongNhap = soLuongNhap;
	}
}
