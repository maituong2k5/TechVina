
package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO trả về thông tin giá bán và lịch sử giá của phiên bản sản phẩm.
 */
public class GiaBanResponseDTO {

	private Integer maLSG;
	private Integer maPB;
	private Integer maSP;
	private String tenSP;
	private String sku;
	private BigDecimal gia;
	private LocalDateTime ngayBatDau;
	private LocalDateTime ngayKetThuc;
	private Boolean dangApDung;

	public GiaBanResponseDTO() {
	}

	public Integer getMaLSG() {
		return maLSG;
	}

	public void setMaLSG(Integer maLSG) {
		this.maLSG = maLSG;
	}

	public Integer getMaPB() {
		return maPB;
	}

	public void setMaPB(Integer maPB) {
		this.maPB = maPB;
	}

	public Integer getMaSP() {
		return maSP;
	}

	public void setMaSP(Integer maSP) {
		this.maSP = maSP;
	}

	public String getTenSP() {
		return tenSP;
	}

	public void setTenSP(String tenSP) {
		this.tenSP = tenSP;
	}

	public String getSku() {
		return sku;
	}

	public void setSku(String sku) {
		this.sku = sku;
	}

	public BigDecimal getGia() {
		return gia;
	}

	public void setGia(BigDecimal gia) {
		this.gia = gia;
	}

	public LocalDateTime getNgayBatDau() {
		return ngayBatDau;
	}

	public void setNgayBatDau(LocalDateTime ngayBatDau) {
		this.ngayBatDau = ngayBatDau;
	}

	public LocalDateTime getNgayKetThuc() {
		return ngayKetThuc;
	}

	public void setNgayKetThuc(LocalDateTime ngayKetThuc) {
		this.ngayKetThuc = ngayKetThuc;
	}

	public Boolean getDangApDung() {
		return dangApDung;
	}

	public void setDangApDung(Boolean dangApDung) {
		this.dangApDung = dangApDung;
	}
}
