
package com.phoneshop.dto;

/**
 * DTO tiếp nhận dữ liệu thêm và cập nhật phiên bản sản phẩm từ Frontend.
 */
public class PhienBanRequestDTO {

	private Integer maSP;
	private Integer maCauHinh;
	private Integer maMau;
	private Integer maThiTruong;
	private String sku;
	private Boolean noiBat;

	public Integer getMaSP() {
		return maSP;
	}

	public void setMaSP(Integer maSP) {
		this.maSP = maSP;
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

	public Integer getMaThiTruong() {
		return maThiTruong;
	}

	public void setMaThiTruong(Integer maThiTruong) {
		this.maThiTruong = maThiTruong;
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
