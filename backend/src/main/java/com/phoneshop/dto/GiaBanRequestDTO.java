
package com.phoneshop.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/**
 * DTO tiếp nhận yêu cầu thiết lập hoặc cập nhật giá bán của phiên bản sản phẩm.
 */
public class GiaBanRequestDTO {

	@NotNull(message = "Mã phiên bản không được để trống")
	private Integer maPB;

	@NotNull(message = "Giá bán không được để trống")
	@DecimalMin(value = "0.01", message = "Giá bán phải lớn hơn 0")
	@Digits(integer = 13, fraction = 2, message = "Giá bán không đúng định dạng")
	private BigDecimal gia;

	public GiaBanRequestDTO() {
	}

	public Integer getMaPB() {
		return maPB;
	}

	public void setMaPB(Integer maPB) {
		this.maPB = maPB;
	}

	public BigDecimal getGia() {
		return gia;
	}

	public void setGia(BigDecimal gia) {
		this.gia = gia;
	}
}
