package com.phoneshop.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * DTO tiếp nhận thông tin tạo nhân viên mới. Chỉ dành cho chức năng quản trị
 * của ADMIN.
 */
public class TaoNhanVienRequestDTO {

	// Họ tên nhân viên.
	@NotBlank(message = "Họ tên không được để trống")
	@Size(max = 100, message = "Họ tên không được vượt quá 100 ký tự")
	private String hoTen;

	// Ngày sinh nhân viên.
	@NotNull(message = "Ngày sinh không được để trống")
	@Past(message = "Ngày sinh phải nhỏ hơn ngày hiện tại")
	private LocalDate ngaySinh;

	// Giới tính nhân viên.
	@Size(max = 20, message = "Giới tính không được vượt quá 20 ký tự")
	private String gioiTinh;

	// Email sử dụng để đăng nhập bằng AWS Cognito.
	@NotBlank(message = "Email không được để trống")
	@Email(message = "Email không đúng định dạng")
	@Size(max = 100, message = "Email không được vượt quá 100 ký tự")
	private String email;

	// Đường dẫn ảnh đại diện nhân viên.
	@Size(max = 255, message = "Đường dẫn ảnh không được vượt quá 255 ký tự")
	private String duongDanAnh;

	// Constructor không tham số.
	public TaoNhanVienRequestDTO() {
	}

	// Getter và Setter.
	public String getHoTen() {
		return hoTen;
	}

	public void setHoTen(String hoTen) {
		this.hoTen = hoTen;
	}

	public LocalDate getNgaySinh() {
		return ngaySinh;
	}

	public void setNgaySinh(LocalDate ngaySinh) {
		this.ngaySinh = ngaySinh;
	}

	public String getGioiTinh() {
		return gioiTinh;
	}

	public void setGioiTinh(String gioiTinh) {
		this.gioiTinh = gioiTinh;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getDuongDanAnh() {
		return duongDanAnh;
	}

	public void setDuongDanAnh(String duongDanAnh) {
		this.duongDanAnh = duongDanAnh;
	}
}