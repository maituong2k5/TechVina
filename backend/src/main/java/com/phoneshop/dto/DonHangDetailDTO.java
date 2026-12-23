
package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO trả về thông tin chi tiết một đơn hàng.
 */
public class DonHangDetailDTO {

	private Integer maDH;
	private String trangThaiDonHang;
	private LocalDateTime ngayDat;

	private String emailNhanHang;
	public String getEmailNhanHang() { return emailNhanHang; }
	private String hoTenNguoiNhan;
	private String soDienThoaiNguoiNhan;
	private String tinhThanh;
	private String quanHuyen;
	private String phuongXa;
	private String diaChiChiTiet;

	private BigDecimal tongTien;
	private List<ChiTietDonHangResponseDTO> danhSachSanPham;

	public DonHangDetailDTO(Integer maDH, String trangThaiDonHang, LocalDateTime ngayDat, String hoTenNguoiNhan,
			String emailNhanHang, String soDienThoaiNguoiNhan, String tinhThanh, String quanHuyen, String phuongXa, String diaChiChiTiet,
			BigDecimal tongTien, List<ChiTietDonHangResponseDTO> danhSachSanPham) {

		this.emailNhanHang = emailNhanHang;
		this.maDH = maDH;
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
	}

	public Integer getMaDH() {
		return maDH;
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
}
