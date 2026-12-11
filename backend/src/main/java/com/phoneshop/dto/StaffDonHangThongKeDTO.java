package com.phoneshop.dto;

/**
 * DTO thống kê số lượng đơn hàng dành cho nhân viên.
 */
public class StaffDonHangThongKeDTO {

	private long tongDonHang;
	private long choXacNhan;
	private long daXacNhan;
	private long dangChuanBi;
	private long dangGiao;
	private long daGiao;
	private long daHuy;

	public StaffDonHangThongKeDTO(long tongDonHang, long choXacNhan, long daXacNhan, long dangChuanBi, long dangGiao,
			long daGiao, long daHuy) {

		this.tongDonHang = tongDonHang;
		this.choXacNhan = choXacNhan;
		this.daXacNhan = daXacNhan;
		this.dangChuanBi = dangChuanBi;
		this.dangGiao = dangGiao;
		this.daGiao = daGiao;
		this.daHuy = daHuy;
	}

	public long getTongDonHang() {
		return tongDonHang;
	}

	public long getChoXacNhan() {
		return choXacNhan;
	}

	public long getDaXacNhan() {
		return daXacNhan;
	}

	public long getDangChuanBi() {
		return dangChuanBi;
	}

	public long getDangGiao() {
		return dangGiao;
	}

	public long getDaGiao() {
		return daGiao;
	}

	public long getDaHuy() {
		return daHuy;
	}
}