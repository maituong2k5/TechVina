package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO trả về thông tin chi tiết đơn hàng dành cho nhân viên và quản trị viên.
 */
public class StaffDonHangDetailDTO {

	private Integer maDH;
	private Integer maTrangThai;
	private String trangThaiDonHang;
	private LocalDateTime ngayDat;

	// Thông tin người nhận.
	private String hoTenNguoiNhan;
	private String soDienThoaiNguoiNhan;

	// Địa chỉ giao hàng.
	private String tinhThanh;
	private String quanHuyen;
	private String phuongXa;
	private String diaChiChiTiet;

	// Thông tin đơn hàng.
	private BigDecimal tongTien;
	private List<ChiTietDonHangResponseDTO> danhSachSanPham;

	// Thông tin thanh toán.
	private Integer maTT;
	private String phuongThucThanhToan;
	private String trangThaiThanhToan;
	private BigDecimal soTienThanhToan;
	private LocalDateTime ngayThanhToan;

	public StaffDonHangDetailDTO(Integer maDH, Integer maTrangThai, String trangThaiDonHang, LocalDateTime ngayDat,
			String hoTenNguoiNhan, String soDienThoaiNguoiNhan, String tinhThanh, String quanHuyen, String phuongXa,
			String diaChiChiTiet, BigDecimal tongTien, List<ChiTietDonHangResponseDTO> danhSachSanPham, Integer maTT,
			String phuongThucThanhToan, String trangThaiThanhToan, BigDecimal soTienThanhToan,
			LocalDateTime ngayThanhToan) {

		this.maDH = maDH;
		this.maTrangThai = maTrangThai;
		this.trangThaiDonHang = trangThaiDonHang;
		this.ngayDat = ngayDat;
		this.hoTenNguoiNhan = hoTenNguoiNhan;
		this.soDienThoaiNguoiNhan = soDienThoaiNguoiNhan;
		this.tinhThanh = tinhThanh;
		this.quanHuyen = quanHuyen;
		this.phuongXa = phuongXa;
		this.diaChiChiTiet = diaChiChiTiet;
		this.tongTien = tongTien;
		this.danhSachSanPham = danhSachSanPham;
		this.maTT = maTT;
		this.phuongThucThanhToan = phuongThucThanhToan;
		this.trangThaiThanhToan = trangThaiThanhToan;
		this.soTienThanhToan = soTienThanhToan;
		this.ngayThanhToan = ngayThanhToan;
	}

	public Integer getMaDH() {
		return maDH;
	}

	public Integer getMaTrangThai() {
		return maTrangThai;
	}

	public String getTrangThaiDonHang() {
		return trangThaiDonHang;
	}

	public LocalDateTime getNgayDat() {
		return ngayDat;
	}

	public String getHoTenNguoiNhan() {
		return hoTenNguoiNhan;
	}

	public String getSoDienThoaiNguoiNhan() {
		return soDienThoaiNguoiNhan;
	}

	public String getTinhThanh() {
		return tinhThanh;
	}

	public String getQuanHuyen() {
		return quanHuyen;
	}

	public String getPhuongXa() {
		return phuongXa;
	}

	public String getDiaChiChiTiet() {
		return diaChiChiTiet;
	}

	public BigDecimal getTongTien() {
		return tongTien;
	}

	public List<ChiTietDonHangResponseDTO> getDanhSachSanPham() {
		return danhSachSanPham;
	}

	public Integer getMaTT() {
		return maTT;
	}

	public String getPhuongThucThanhToan() {
		return phuongThucThanhToan;
	}

	public String getTrangThaiThanhToan() {
		return trangThaiThanhToan;
	}

	public BigDecimal getSoTienThanhToan() {
		return soTienThanhToan;
	}

	public LocalDateTime getNgayThanhToan() {
		return ngayThanhToan;
	}
}