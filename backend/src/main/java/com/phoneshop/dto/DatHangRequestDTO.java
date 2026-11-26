
package com.phoneshop.dto;

import java.util.List;

/**
 * DTO nhận thông tin đặt hàng từ khách hàng. Giá bán và tổng tiền được Backend
 * tự tính.
 */
public class DatHangRequestDTO {

	// Thông tin người nhận.
	private String hoTenNguoiNhan;
	private String soDienThoaiNguoiNhan;

	// Địa chỉ giao hàng.
	private String tinhThanh;
	private String quanHuyen;
	private String phuongXa;
	private String diaChiChiTiet;
	// NEW: Địa chỉ sau sáp nhập.
	// OLD: Địa chỉ trước sáp nhập.
	private String loaiDiaChi;

	// Danh sách phiên bản sản phẩm cần mua.
	private List<ChiTietDatHangRequestDTO> danhSachSanPham;

	public DatHangRequestDTO() {
	}

	public String getHoTenNguoiNhan() {
		return hoTenNguoiNhan;
	}

	public void setHoTenNguoiNhan(String hoTenNguoiNhan) {
		this.hoTenNguoiNhan = hoTenNguoiNhan;
	}

	public String getSoDienThoaiNguoiNhan() {
		return soDienThoaiNguoiNhan;
	}

	public void setSoDienThoaiNguoiNhan(String soDienThoaiNguoiNhan) {
		this.soDienThoaiNguoiNhan = soDienThoaiNguoiNhan;
	}

	public String getTinhThanh() {
		return tinhThanh;
	}

	public void setTinhThanh(String tinhThanh) {
		this.tinhThanh = tinhThanh;
	}

	public String getQuanHuyen() {
		return quanHuyen;
	}

	public void setQuanHuyen(String quanHuyen) {
		this.quanHuyen = quanHuyen;
	}

	public String getPhuongXa() {
		return phuongXa;
	}

	public void setPhuongXa(String phuongXa) {
		this.phuongXa = phuongXa;
	}

	public String getDiaChiChiTiet() {
		return diaChiChiTiet;
	}

	public void setDiaChiChiTiet(String diaChiChiTiet) {
		this.diaChiChiTiet = diaChiChiTiet;
	}

	public List<ChiTietDatHangRequestDTO> getDanhSachSanPham() {
		return danhSachSanPham;
	}

	public void setDanhSachSanPham(List<ChiTietDatHangRequestDTO> danhSachSanPham) {
		this.danhSachSanPham = danhSachSanPham;
	}

	public String getLoaiDiaChi() {
		return loaiDiaChi;
	}

	public void setLoaiDiaChi(String loaiDiaChi) {
		this.loaiDiaChi = loaiDiaChi;
	}

}
