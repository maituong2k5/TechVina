package com.phoneshop.dto;

import jakarta.validation.constraints.NotNull;

/**
 * DTO tiếp nhận yêu cầu khóa hoặc mở khóa tài khoản nhân viên.
 *
 * Chỉ dành cho ADMIN.
 */
public class CapNhatTrangThaiNhanVienRequestDTO {

	// Trạng thái hiện tại mà Frontend đang hiển thị.
	// Dùng để kiểm tra dữ liệu đã bị thay đổi hay chưa.
	@NotNull(message = "Trạng thái hiện tại không được để trống")
	private Boolean trangThaiHienTai;

	// Trạng thái mới của tài khoản nhân viên.
	// true: Mở khóa tài khoản.
	// false: Khóa tài khoản.
	@NotNull(message = "Trạng thái mới không được để trống")
	private Boolean trangThai;

	// Constructor không tham số.
	public CapNhatTrangThaiNhanVienRequestDTO() {
	}

	// Getter và Setter.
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