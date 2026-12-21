
package com.phoneshop.dto;

public class SanPhamRequestDTO {

	private String tenSP;
	private String maModel;
	private Integer maDanhMuc;
	private Integer maHang;
	private String moTa;
	private Boolean trangThai;

	public String getTenSP() {
		return tenSP;
	}

	public void setTenSP(String tenSP) {
		this.tenSP = tenSP;
	}

	public String getMaModel() {
		return maModel;
	}

	public void setMaModel(String maModel) {
		this.maModel = maModel;
	}

	public Integer getMaDanhMuc() {
		return maDanhMuc;
	}

	public void setMaDanhMuc(Integer maDanhMuc) {
		this.maDanhMuc = maDanhMuc;
	}

	public Integer getMaHang() {
		return maHang;
	}

	public void setMaHang(Integer maHang) {
		this.maHang = maHang;
	}

	public String getMoTa() {
		return moTa;
	}

	public void setMoTa(String moTa) {
		this.moTa = moTa;
	}

	public Boolean getTrangThai() {
		return trangThai;
	}

	public void setTrangThai(Boolean trangThai) {
		this.trangThai = trangThai;
	}

    private String ngayLenKe;
    private boolean ngayLenKeProvided;

    public String getNgayLenKe() {
        return ngayLenKe;
    }

    public void setNgayLenKe(String ngayLenKe) {
        this.ngayLenKe = ngayLenKe;
        this.ngayLenKeProvided = true;
    }

    public boolean hasNgayLenKe() {
        return ngayLenKeProvided;
    }
}