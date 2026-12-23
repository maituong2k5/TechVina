
package com.phoneshop.dto;

/**
 * DTO trả về thông tin tồn kho dành cho ADMIN và STAFF.
 */
public class TonKhoResponseDTO {

	// Thông tin bản ghi tồn kho
	private Integer maTonKho;

	// Thông tin kho hàng
	private Integer maKho;
	private String tenKho;
	private String diaChi;

	// Thông tin phiên bản sản phẩm
	private Integer maPB;
	private String sku;

	// Thông tin sản phẩm
	private Integer maSP;
	private String tenSP;

	// Số lượng tồn kho
	private Integer soLuongTon;

	// Constructor không tham số
	public TonKhoResponseDTO() {
	}

	public Integer getMaTonKho() {
		return maTonKho;
	}

	public void setMaTonKho(Integer maTonKho) {
		this.maTonKho = maTonKho;
	}

	public Integer getMaKho() {
		return maKho;
	}

	public void setMaKho(Integer maKho) {
		this.maKho = maKho;
	}

	public String getTenKho() {
		return tenKho;
	}

	public void setTenKho(String tenKho) {
		this.tenKho = tenKho;
	}

	public String getDiaChi() {
		return diaChi;
	}

	public void setDiaChi(String diaChi) {
		this.diaChi = diaChi;
	}

	public Integer getMaPB() {
		return maPB;
	}

	public void setMaPB(Integer maPB) {
		this.maPB = maPB;
	}

	public String getSku() {
		return sku;
	}

	public void setSku(String sku) {
		this.sku = sku;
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

	public Integer getSoLuongTon() {
		return soLuongTon;
	}

	public void setSoLuongTon(Integer soLuongTon) {
		this.soLuongTon = soLuongTon;
	}
}
