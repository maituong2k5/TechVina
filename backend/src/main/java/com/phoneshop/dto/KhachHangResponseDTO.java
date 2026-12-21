package com.phoneshop.dto;

import java.time.LocalDate;

/**
 * DTO trả về thông tin khách hàng dành cho ADMIN.
 */
public class KhachHangResponseDTO {

	private Integer maKH;
	private String hoTen;
	private String email;
	private String soDienThoai;
	private LocalDate ngaySinh;
	private String gioiTinh;
	private Boolean trangThai;
	private Integer maVaiTro;
	private String tenVaiTro;
	private Boolean daLienKetCognito;

	public KhachHangResponseDTO() {
	}

	public Integer getMaKH() {
		return maKH;
	}

	public void setMaKH(Integer maKH) {
		this.maKH = maKH;
	}

	public String getHoTen() {
		return hoTen;
	}

	public void setHoTen(String hoTen) {
		this.hoTen = hoTen;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getSoDienThoai() {
		return soDienThoai;
	}

	public void setSoDienThoai(String soDienThoai) {
		this.soDienThoai = soDienThoai;
	}

	public LocalDate getNgaySinh() {
		return ngaySinh;
	}

	public void setNgaySinh(LocalDate ngaySinh) {
		this.ngaySinh = ngaySinh;
	}

	public String getGioiTinh() {
		return gioiTinh;
	}

	public void setGioiTinh(String gioiTinh) {
		this.gioiTinh = gioiTinh;
	}

	public Boolean getTrangThai() {
		return trangThai;
	}

	public void setTrangThai(Boolean trangThai) {
		this.trangThai = trangThai;
	}

	public Integer getMaVaiTro() {
		return maVaiTro;
	}

	public void setMaVaiTro(Integer maVaiTro) {
		this.maVaiTro = maVaiTro;
	}

	public String getTenVaiTro() {
		return tenVaiTro;
	}

	public void setTenVaiTro(String tenVaiTro) {
		this.tenVaiTro = tenVaiTro;
	}

	public Boolean getDaLienKetCognito() {
		return daLienKetCognito;
	}

	public void setDaLienKetCognito(Boolean daLienKetCognito) {
		this.daLienKetCognito = daLienKetCognito;
	}
}