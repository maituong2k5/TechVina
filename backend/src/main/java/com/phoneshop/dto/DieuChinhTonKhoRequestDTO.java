
package com.phoneshop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * DTO tiếp nhận yêu cầu điều chỉnh số lượng tồn kho thực tế.
 */
public class DieuChinhTonKhoRequestDTO {

	// Số lượng tồn kho mới sau khi kiểm kê
	@NotNull(message = "Số lượng tồn không được để trống")
	@Min(value = 0, message = "Số lượng tồn không được âm")
	private Integer soLuongTon;

	// Số lượng tồn mà nhân viên nhìn thấy trước khi điều chỉnh
	@NotNull(message = "Số lượng tồn hiện tại không được để trống")
	@Min(value = 0, message = "Số lượng tồn hiện tại không được âm")
	private Integer soLuongTonHienTai;

	// Constructor không tham số
	public DieuChinhTonKhoRequestDTO() {
	}

	public Integer getSoLuongTon() {
		return soLuongTon;
	}

	public void setSoLuongTon(Integer soLuongTon) {
		this.soLuongTon = soLuongTon;
	}

	public Integer getSoLuongTonHienTai() {
		return soLuongTonHienTai;
	}

	public void setSoLuongTonHienTai(Integer soLuongTonHienTai) {
		this.soLuongTonHienTai = soLuongTonHienTai;
	}
}
