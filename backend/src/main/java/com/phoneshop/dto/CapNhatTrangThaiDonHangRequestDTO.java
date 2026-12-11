package com.phoneshop.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO tiếp nhận yêu cầu cập nhật trạng thái đơn hàng từ nhân viên hoặc quản trị
 * viên.
 */
public class CapNhatTrangThaiDonHangRequestDTO {

	@NotNull(message = "Mã trạng thái không được để trống")
	@Positive(message = "Mã trạng thái phải lớn hơn 0")
	private Integer maTrangThai;

	// Xác nhận nhân viên đã thu đủ tiền COD.
	private Boolean daThuTienCOD;

	public CapNhatTrangThaiDonHangRequestDTO() {
	}

	public Integer getMaTrangThai() {
		return maTrangThai;
	}

	public void setMaTrangThai(Integer maTrangThai) {
		this.maTrangThai = maTrangThai;
	}

	public Boolean getDaThuTienCOD() {
		return daThuTienCOD;
	}

	public void setDaThuTienCOD(Boolean daThuTienCOD) {
		this.daThuTienCOD = daThuTienCOD;
	}
}