
package com.phoneshop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * DTO tiếp nhận yêu cầu cập nhật trạng thái thanh toán dành cho ADMIN và STAFF.
 */
public class CapNhatThanhToanRequestDTO {

	@NotBlank(message = "Trạng thái thanh toán không được để trống")
	@Pattern(regexp = "DA_THANH_TOAN", message = "Trạng thái thanh toán mới không hợp lệ")
	private String trangThaiThanhToan;

	@NotBlank(message = "Trạng thái thanh toán hiện tại không được để trống")
	@Pattern(regexp = "CHUA_THANH_TOAN|DA_THANH_TOAN", message = "Trạng thái thanh toán hiện tại không hợp lệ")
	private String trangThaiThanhToanHienTai;

	// Constructor mặc định.
	public CapNhatThanhToanRequestDTO() {
	}

	public String getTrangThaiThanhToan() {
		return trangThaiThanhToan;
	}

	public void setTrangThaiThanhToan(String trangThaiThanhToan) {
		this.trangThaiThanhToan = trangThaiThanhToan;
	}

	public String getTrangThaiThanhToanHienTai() {
		return trangThaiThanhToanHienTai;
	}

	public void setTrangThaiThanhToanHienTai(String trangThaiThanhToanHienTai) {
		this.trangThaiThanhToanHienTai = trangThaiThanhToanHienTai;
	}
}
