
package com.phoneshop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO trả về thông tin chi tiết đơn hàng dành cho ADMIN và STAFF.
 */
public class AdminDonHangDetailDTO extends AdminDonHangSummaryDTO {

	// Địa chỉ giao hàng.
	private String tinhThanh;
	private String quanHuyen;
	private String phuongXa;
	private String diaChiChiTiet;

	// Thông tin thanh toán.
	private Integer maTT;
	private BigDecimal soTienThanhToan;
	private LocalDateTime ngayThanhToan;

	// Danh sách sản phẩm trong đơn hàng.
	private List<ChiTietDonHangResponseDTO> danhSachSanPham = new ArrayList<>();

	public AdminDonHangDetailDTO() {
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

	public Integer getMaTT() {
		return maTT;
	}

	public void setMaTT(Integer maTT) {
		this.maTT = maTT;
	}

	public BigDecimal getSoTienThanhToan() {
		return soTienThanhToan;
	}

	public void setSoTienThanhToan(BigDecimal soTienThanhToan) {
		this.soTienThanhToan = soTienThanhToan;
	}

	public LocalDateTime getNgayThanhToan() {
		return ngayThanhToan;
	}

	public void setNgayThanhToan(LocalDateTime ngayThanhToan) {
		this.ngayThanhToan = ngayThanhToan;
	}

	public List<ChiTietDonHangResponseDTO> getDanhSachSanPham() {
		return danhSachSanPham;
	}

	public void setDanhSachSanPham(List<ChiTietDonHangResponseDTO> danhSachSanPham) {
		this.danhSachSanPham = danhSachSanPham;
	}
}
