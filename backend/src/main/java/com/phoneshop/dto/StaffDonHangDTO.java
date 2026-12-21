package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO hiển thị thông tin đơn hàng dành cho nhân viên quản lý.
 */
public class StaffDonHangDTO {

	private Integer maDH;
	private String hoTenNguoiNhan;
	private String soDienThoaiNguoiNhan;
	private Integer maTrangThai;
	private String trangThaiDonHang;
	private BigDecimal tongTien;
	private LocalDateTime ngayDat;

	public StaffDonHangDTO(Integer maDH, String hoTenNguoiNhan, String soDienThoaiNguoiNhan, Integer maTrangThai,
			String trangThaiDonHang, BigDecimal tongTien, LocalDateTime ngayDat) {

		this.maDH = maDH;
		this.hoTenNguoiNhan = hoTenNguoiNhan;
		this.soDienThoaiNguoiNhan = soDienThoaiNguoiNhan;
		this.maTrangThai = maTrangThai;
		this.trangThaiDonHang = trangThaiDonHang;
		this.tongTien = tongTien;
		this.ngayDat = ngayDat;
	}

	public Integer getMaDH() {
		return maDH;
	}

	public String getHoTenNguoiNhan() {
		return hoTenNguoiNhan;
	}

	public String getSoDienThoaiNguoiNhan() {
		return soDienThoaiNguoiNhan;
	}

	public Integer getMaTrangThai() {
		return maTrangThai;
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