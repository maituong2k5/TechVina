
package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO hiển thị thông tin tóm tắt đơn hàng của khách hàng.
 */
public class DonHangSummaryDTO {

	private Integer maDH;
	private String trangThaiDonHang;
	private BigDecimal tongTien;
	private LocalDateTime ngayDat;

	public DonHangSummaryDTO(Integer maDH, String trangThaiDonHang, BigDecimal tongTien, LocalDateTime ngayDat) {

		this.maDH = maDH;
		this.trangThaiDonHang = trangThaiDonHang;
		this.tongTien = tongTien;
		this.ngayDat = ngayDat;
	}

	public Integer getMaDH() {
		return maDH;
	}

	public String getTrangThaiDonHang() {
		return trangThaiDonHang;
	}

	public BigDecimal getTongTien() {
		return tongTien;
	}

	public LocalDateTime getNgayDat() {
		return ngayDat;
	}
}
