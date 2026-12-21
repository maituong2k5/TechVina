package com.phoneshop.dto;

import jakarta.validation.constraints.NotNull;

/**
 * DTO xử lý yêu cầu cập nhật trạng thái khách hàng.
 */
public class CapNhatTrangThaiKhachHangRequestDTO {

	// Trạng thái hiện tại của tài khoản.
	// Dùng để kiểm tra dữ liệu trước khi cập nhật.
	@NotNull(message = "Trạng thái hiện tại không được để trống")
	private Boolean trangThaiHienTai;

	// Trạng thái mới:
	// true: Hoạt động.
	// false: Bị khóa.
	@NotNull(message = "Trạng thái mới không được để trống")
	private Boolean trangThai;

	public CapNhatTrangThaiKhachHangRequestDTO() {
	}

	public Boolean getTrangThaiHienTai() {
		return trangThaiHienTai;
	}

	public void setTrangThaiHienTai(Boolean trangThaiHienTai) {
		this.trangThaiHienTai = trangThaiHienTai;
	}

	public Boolean getTrangThai() {
		return trangThai;
	}

	public void setTrangThai(Boolean trangThai) {
		this.trangThai = trangThai;
	}
}