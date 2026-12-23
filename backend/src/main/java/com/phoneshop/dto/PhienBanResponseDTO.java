
package com.phoneshop.dto;

/**
 * DTO trả về thông tin phiên bản sản phẩm cho giao diện quản lý của ADMIN và
 * STAFF.
 */
public class PhienBanResponseDTO {

	private Integer maPB;
	private Integer maSP;
	private String tenSP;
	private Integer maCauHinh;
	private Integer maMau;
	private String tenMau;
	private Integer maThiTruong;
	private String tenThiTruong;
	private String sku;
	private Boolean noiBat;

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

	public Integer getMaCauHinh() {
		return maCauHinh;
	}

	public void setMaCauHinh(Integer maCauHinh) {
		this.maCauHinh = maCauHinh;
	}

	public Integer getMaMau() {
		return maMau;
	}

	public void setMaMau(Integer maMau) {
		this.maMau = maMau;
	}

	public String getTenMau() {
		return tenMau;
	}

	public void setTenMau(String tenMau) {
		this.tenMau = tenMau;
	}

	public Integer getMaThiTruong() {
		return maThiTruong;
	}

	public void setMaThiTruong(Integer maThiTruong) {
		this.maThiTruong = maThiTruong;
	}

	public String getTenThiTruong() {
		return tenThiTruong;
	}

	public void setTenThiTruong(String tenThiTruong) {
		this.tenThiTruong = tenThiTruong;
	}

	public String getSku() {
		return sku;
	}

	public void setSku(String sku) {
		this.sku = sku;
	}

	public Boolean getNoiBat() {
		return noiBat;
	}

	public void setNoiBat(Boolean noiBat) {
		this.noiBat = noiBat;
	}
}
