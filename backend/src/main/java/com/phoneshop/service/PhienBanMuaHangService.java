
package com.phoneshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.phoneshop.dto.PhienBanMuaHangDTO;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.repository.PhienBanRepository;
import com.phoneshop.repository.TonKhoRepository;

/**
 * Service xử lý thông tin phiên bản phục vụ chức năng mua hàng.
 */
@Service
public class PhienBanMuaHangService {

	private final PhienBanRepository phienBanRepository;
	private final TonKhoRepository tonKhoRepository;
	private final GiaBanService giaBanService;

	public PhienBanMuaHangService(PhienBanRepository phienBanRepository, TonKhoRepository tonKhoRepository,
			GiaBanService giaBanService) {

		this.phienBanRepository = phienBanRepository;
		this.tonKhoRepository = tonKhoRepository;
		this.giaBanService = giaBanService;
	}

	/**
	 * Lấy danh sách phiên bản kèm giá bán, khuyến mãi và số lượng tồn kho.
	 */
	public List<PhienBanMuaHangDTO> layDanhSachPhienBan(Integer maSP) {

		List<PhienBan> danhSachPhienBan = phienBanRepository.findBySanPham_MaSPOrderByMaPBAsc(maSP);

		List<PhienBanMuaHangDTO> ketQua = new ArrayList<>();

		LocalDateTime thoiGianHienTai = LocalDateTime.now();

		for (PhienBan phienBan : danhSachPhienBan) {

			Integer maPB = phienBan.getMaPB();

			// Lấy giá gốc thông qua GiaBanService.
			BigDecimal giaGoc = giaBanService.layGiaGoc(maPB);

			// Lấy tổng tồn kho của phiên bản.
			Long soLuongTon = tonKhoRepository.tinhTongSoLuongTon(maPB);

			// Tạo DTO với thông tin phiên bản.
			PhienBanMuaHangDTO dto = new PhienBanMuaHangDTO(maPB, phienBan.getSku(),
					phienBan.getCauHinhDungLuong() == null ? null : phienBan.getCauHinhDungLuong().getRam().getDungLuong(),
					phienBan.getCauHinhDungLuong() == null ? null : phienBan.getCauHinhDungLuong().getRom().getDungLuong(), phienBan.getMauSac().getTenMau(), giaGoc,
					soLuongTon);

			// Trường hợp chưa có giá bán hợp lệ.
			if (giaGoc == null || giaGoc.compareTo(BigDecimal.ZERO) <= 0) {

				dto.setGiaSauGiam(giaGoc);
				dto.setPhanTramGiam(BigDecimal.ZERO);
				dto.setCoGiamGia(false);

				ketQua.add(dto);
				continue;
			}

			// Tính giá sau giảm bằng Service dùng chung.
			BigDecimal giaSauGiam = giaBanService.tinhGiaSauGiam(maPB, giaGoc, thoiGianHienTai);

			// Tính số tiền được giảm.
			BigDecimal soTienGiam = giaGoc.subtract(giaSauGiam);

			// Tính phần trăm giảm thực tế.
			BigDecimal phanTramGiam = soTienGiam.multiply(new BigDecimal("100")).divide(giaGoc, 2,
					RoundingMode.HALF_UP);

			// Gán thông tin khuyến mãi vào DTO.
			dto.setGiaSauGiam(giaSauGiam);
			dto.setPhanTramGiam(phanTramGiam);
			dto.setCoGiamGia(soTienGiam.compareTo(BigDecimal.ZERO) > 0);

			ketQua.add(dto);
		}

		return ketQua;
	}
}
