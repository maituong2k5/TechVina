
package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO trả về thông tin đơn hàng sau khi đặt hàng thành công.
 */
public class DatHangResponseDTO {

	private Integer maDH;
	private BigDecimal tongTien;
	private String trangThaiDonHang;
	private String phuongThucThanhToan;
	private String trangThaiThanhToan;
	private LocalDateTime ngayDat;

	public DatHangResponseDTO() {
	}

	public DatHangResponseDTO(Integer maDH, BigDecimal tongTien, String trangThaiDonHang, String phuongThucThanhToan,
			String trangThaiThanhToan, LocalDateTime ngayDat) {

		this.maDH = maDH;
		this.tongTien = tongTien;
		this.trangThaiDonHang = trangThaiDonHang;
		this.phuongThucThanhToan = phuongThucThanhToan;
		this.trangThaiThanhToan = trangThaiThanhToan;
		this.ngayDat = ngayDat;
	}

	public Integer getMaDH() {
		return maDH;
	}

	public void setMaDH(Integer maDH) {
		this.maDH = maDH;
	}

	public BigDecimal getTongTien() {
		return tongTien;
	}

	public void setTongTien(BigDecimal tongTien) {
		this.tongTien = tongTien;
	}

	public String getTrangThaiDonHang() {
		return trangThaiDonHang;
	}

	public void setTrangThaiDonHang(String trangThaiDonHang) {
		this.trangThaiDonHang = trangThaiDonHang;
	}

	public String getPhuongThucThanhToan() {
		return phuongThucThanhToan;
	}

	public void setPhuongThucThanhToan(String phuongThucThanhToan) {
		this.phuongThucThanhToan = phuongThucThanhToan;
	}

	public String getTrangThaiThanhToan() {
		return trangThaiThanhToan;
	}

	public void setTrangThaiThanhToan(String trangThaiThanhToan) {
		this.trangThaiThanhToan = trangThaiThanhToan;
	}

	public LocalDateTime getNgayDat() {
		return ngayDat;
	}

	public void setNgayDat(LocalDateTime ngayDat) {
		this.ngayDat = ngayDat;
	}
}
