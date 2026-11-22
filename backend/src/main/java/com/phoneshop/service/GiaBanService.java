
package com.phoneshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.phoneshop.entity.ChiTietGiamGia;
import com.phoneshop.entity.LichSuGia;
import com.phoneshop.repository.ChiTietGiamGiaRepository;
import com.phoneshop.repository.LichSuGiaRepository;

/**
 * Service tính giá bán hiện tại và giá sau giảm của từng phiên bản sản phẩm.
 */
@Service
public class GiaBanService {

	private final LichSuGiaRepository lichSuGiaRepository;
	private final ChiTietGiamGiaRepository chiTietGiamGiaRepository;

	public GiaBanService(LichSuGiaRepository lichSuGiaRepository, ChiTietGiamGiaRepository chiTietGiamGiaRepository) {

		this.lichSuGiaRepository = lichSuGiaRepository;
		this.chiTietGiamGiaRepository = chiTietGiamGiaRepository;
	}

	/**
	 * Lấy giá gốc hiện tại của phiên bản.
	 */
	public BigDecimal layGiaGoc(Integer maPB) {

		return lichSuGiaRepository.findFirstByPhienBan_MaPBAndNgayKetThucIsNull(maPB).map(LichSuGia::getGia)
				.orElse(null);
	}

	/**
	 * Tính giá bán sau khi áp dụng khuyến mãi hợp lệ. Nếu có nhiều chương trình,
	 * chọn mức giảm lớn nhất.
	 */
	public BigDecimal tinhGiaSauGiam(Integer maPB, BigDecimal giaGoc, LocalDateTime thoiGianHienTai) {

		if (giaGoc == null || giaGoc.compareTo(BigDecimal.ZERO) <= 0) {
			return giaGoc;
		}

		List<ChiTietGiamGia> danhSachGiamGia = chiTietGiamGiaRepository.findKhuyenMaiDangHoatDong(maPB,
				thoiGianHienTai);

		BigDecimal mucGiamLonNhat = BigDecimal.ZERO;

		for (ChiTietGiamGia chiTiet : danhSachGiamGia) {

			String loaiGiamGia = chiTiet.getGiamGia().getLoaiGiamGia();

			BigDecimal giaTriGiam = chiTiet.getGiaTriGiamRieng() != null ? chiTiet.getGiaTriGiamRieng()
					: chiTiet.getGiamGia().getGiaTriGiam();

			if (giaTriGiam == null || giaTriGiam.compareTo(BigDecimal.ZERO) <= 0) {
				continue;
			}

			BigDecimal soTienGiam;

			if ("PERCENT".equalsIgnoreCase(loaiGiamGia)) {

				BigDecimal phanTram = giaTriGiam.min(new BigDecimal("100"));

				soTienGiam = giaGoc.multiply(phanTram).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

			} else if ("FIXED".equalsIgnoreCase(loaiGiamGia)) {

				soTienGiam = giaTriGiam;

			} else {
				continue;
			}

			soTienGiam = soTienGiam.min(giaGoc);

			if (soTienGiam.compareTo(mucGiamLonNhat) > 0) {
				mucGiamLonNhat = soTienGiam;
			}
		}

		return giaGoc.subtract(mucGiamLonNhat);
	}
}
