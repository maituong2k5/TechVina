
package com.phoneshop.dto;

import java.time.LocalDateTime;

/**
 * DTO trả về thông tin sản phẩm cho trang quản trị.
 */
public class SanPhamResponseDTO {

	private Integer maSP;
	private String tenSP;
	private String maModel;

	private Integer maDanhMuc;
	private String tenDanhMuc;

	private Integer maHang;
	private String tenHang;

	private String moTa;
	private Boolean trangThai;

	// Getter và Setter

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

	public String getTenDanhMuc() {
		return tenDanhMuc;
	}

	public void setTenDanhMuc(String tenDanhMuc) {
		this.tenDanhMuc = tenDanhMuc;
	}

	public Integer getMaHang() {
		return maHang;
	}

	public void setMaHang(Integer maHang) {
		this.maHang = maHang;
	}

	public String getTenHang() {
		return tenHang;
	}

	public void setTenHang(String tenHang) {
		this.tenHang = tenHang;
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

    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime ngayLenKe;

    public LocalDateTime getNgayLenKe() {
        return ngayLenKe;
    }

    public void setNgayLenKe(LocalDateTime ngayLenKe) {
        this.ngayLenKe = ngayLenKe;
    }
}