
package com.phoneshop.dto;

import java.math.BigDecimal;

/**
 * DTO hiển thị một sản phẩm trong chi tiết đơn hàng.
 */
public class ChiTietDonHangResponseDTO {

	private Integer maPB;
    private Integer maSP;
    public Integer getMaSP() { return maSP; }
    public void setMaSP(Integer id) { maSP = id; }
    private final String anh;
    private final String tenMau;
    private final Integer rom;
    private final String danhMuc;

    public String getAnh() { return anh; }
    public String getTenMau() { return tenMau; }
    public Integer getRom() { return rom; }
    public String getDanhMuc() { return danhMuc; }
	private String tenSanPham;
	private Integer soLuong;
	private BigDecimal donGia;
	private BigDecimal thanhTien;

	public ChiTietDonHangResponseDTO(Integer maPB, String tenSanPham, Integer soLuong,
            BigDecimal donGia, BigDecimal thanhTien) {
        this(maPB, tenSanPham, soLuong, donGia, thanhTien, null, null, null, null);
    }

    public ChiTietDonHangResponseDTO(Integer maPB, String tenSanPham, Integer soLuong, BigDecimal donGia,
			BigDecimal thanhTien, String anh, String tenMau, Integer rom, String danhMuc) {
        this.anh = anh;
        this.tenMau = tenMau;
        this.rom = rom;
        this.danhMuc = danhMuc;

		this.maPB = maPB;
		this.tenSanPham = tenSanPham;
		this.soLuong = soLuong;
		this.donGia = donGia;
		this.thanhTien = thanhTien;
	}

	public Integer getMaPB() {
		return maPB;
	}

	public String getTenSanPham() {
		return tenSanPham;
	}

	public Integer getSoLuong() {
		return soLuong;
	}

	public BigDecimal getDonGia() {
		return donGia;
	}

	public BigDecimal getThanhTien() {
		return thanhTien;
	}
}
