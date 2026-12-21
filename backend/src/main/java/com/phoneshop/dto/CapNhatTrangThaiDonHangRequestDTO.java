
package com.phoneshop.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO tiếp nhận yêu cầu cập nhật trạng thái đơn hàng từ ADMIN và STAFF.
 */
public class CapNhatTrangThaiDonHangRequestDTO {

	@NotNull(message = "Mã trạng thái không được để trống")
	@Positive(message = "Mã trạng thái phải lớn hơn 0")
	private Integer maTrangThai;

	// Trạng thái hiện tại mà nhân viên nhìn thấy trên FE.
	@NotNull(message = "Mã trạng thái hiện tại không được để trống")
	@Positive(message = "Mã trạng thái hiện tại phải lớn hơn 0")
	private Integer maTrangThaiHienTai;

	// Constructor mặc định.
	public CapNhatTrangThaiDonHangRequestDTO() {
	}

	public Integer getMaTrangThai() {
		return maTrangThai;
	}

	public void setMaTrangThai(Integer maTrangThai) {
		this.maTrangThai = maTrangThai;
	}

	public Integer getMaTrangThaiHienTai() {
		return maTrangThaiHienTai;
	}

	public void setMaTrangThaiHienTai(Integer maTrangThaiHienTai) {
		this.maTrangThaiHienTai = maTrangThaiHienTai;
	}
}
