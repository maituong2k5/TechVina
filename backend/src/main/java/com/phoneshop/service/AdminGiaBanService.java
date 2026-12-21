
package com.phoneshop.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.GiaBanRequestDTO;
import com.phoneshop.dto.GiaBanResponseDTO;
import com.phoneshop.entity.LichSuGia;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.repository.LichSuGiaRepository;
import com.phoneshop.repository.PhienBanRepository;

/**
 * Service quản lý giá bán dành cho ADMIN và STAFF.
 */
@Service
@Transactional(readOnly = true)
public class AdminGiaBanService {

	private final LichSuGiaRepository lichSuGiaRepository;
	private final PhienBanRepository phienBanRepository;

	public AdminGiaBanService(LichSuGiaRepository lichSuGiaRepository, PhienBanRepository phienBanRepository) {

		this.lichSuGiaRepository = lichSuGiaRepository;
		this.phienBanRepository = phienBanRepository;
	}

	/**
	 * Lấy danh sách giá bán hiện tại. Hỗ trợ tìm kiếm, lọc và phân trang.
	 */
	public Page<GiaBanResponseDTO> layDanhSachGiaHienTai(String keyword, Integer maSP, Integer maPB, int page,
			int size) {

		kiemTraPhanTrang(page, size);

		if (keyword != null) {
			keyword = keyword.trim();

			if (keyword.isEmpty()) {
				keyword = null;
			}
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maLSG"));

		return lichSuGiaRepository.timKiemGiaHienTai(keyword, maSP, maPB, pageable).map(this::chuyenSangDTO);
	}

	/**
	 * Lấy giá hiện tại của một phiên bản.
	 */
	public GiaBanResponseDTO layGiaHienTai(Integer maPB) {

		kiemTraPhienBanTonTai(maPB);

		List<LichSuGia> danhSachGia = lichSuGiaRepository.findByPhienBan_MaPBAndNgayKetThucIsNull(maPB);

		if (danhSachGia.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Phiên bản chưa được thiết lập giá bán");
		}

		if (danhSachGia.size() > 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Phiên bản có nhiều mức giá chưa kết thúc");
		}

		LichSuGia giaHienTai = danhSachGia.get(0);

		if (giaHienTai.getNgayBatDau().isAfter(LocalDateTime.now())) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Giá bán chưa đến thời điểm áp dụng");
		}

		return chuyenSangDTO(giaHienTai);
	}

	/**
	 * Lấy lịch sử giá của một phiên bản.
	 */
	public Page<GiaBanResponseDTO> layLichSuGia(Integer maPB, int page, int size) {

		kiemTraPhanTrang(page, size);
		kiemTraPhienBanTonTai(maPB);

		Pageable pageable = PageRequest.of(page, size);

		return lichSuGiaRepository.findByPhienBan_MaPBOrderByNgayBatDauDesc(maPB, pageable).map(this::chuyenSangDTO);
	}

	/**
	 * Thiết lập hoặc cập nhật giá bán.
	 *
	 * Nếu chưa có giá: tạo giá đầu tiên. Nếu đã có giá: kết thúc giá cũ và tạo giá
	 * mới.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public GiaBanResponseDTO capNhatGiaBan(GiaBanRequestDTO request) {

		kiemTraDuLieu(request);

		Integer maPB = request.getMaPB();
		BigDecimal giaMoi = request.getGia().setScale(2);

		// Khóa phiên bản để hạn chế cập nhật đồng thời.
		PhienBan phienBan = phienBanRepository.findByMaPBForUpdate(maPB).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiên bản sản phẩm"));

		// Lấy các bản ghi giá chưa kết thúc.
		List<LichSuGia> danhSachGia = lichSuGiaRepository.findByPhienBan_MaPBAndNgayKetThucIsNull(maPB);

		// Không tiếp tục nếu dữ liệu không nhất quán.
		if (danhSachGia.size() > 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Phiên bản có nhiều mức giá chưa kết thúc");
		}

		LocalDateTime thoiGianHienTai = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

		// Xử lý nếu phiên bản đã có giá.
		if (!danhSachGia.isEmpty()) {

			LichSuGia giaCu = danhSachGia.get(0);

			if (giaCu.getNgayBatDau().isAfter(thoiGianHienTai)) {

				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Giá hiện tại có thời điểm bắt đầu không hợp lệ");
			}

			// Không tạo lịch sử mới nếu giá không thay đổi.
			if (giaCu.getGia().compareTo(giaMoi) == 0) {
				return chuyenSangDTO(giaCu);
			}

			// Tránh tạo khoảng thời gian giá bằng 0.
			if (!thoiGianHienTai.isAfter(giaCu.getNgayBatDau())) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Vui lòng thử cập nhật giá sau một giây");
			}

			// Kết thúc thời gian áp dụng giá cũ.
			giaCu.setNgayKetThuc(thoiGianHienTai);

			lichSuGiaRepository.saveAndFlush(giaCu);

		} else {

			// Kiểm tra bản ghi gần nhất nếu không có giá mở.
			Page<LichSuGia> lichSuGanNhat = lichSuGiaRepository.findByPhienBan_MaPBOrderByNgayBatDauDesc(maPB,
					PageRequest.of(0, 1));

			if (!lichSuGanNhat.isEmpty()) {

				LichSuGia giaGanNhat = lichSuGanNhat.getContent().get(0);

				if (giaGanNhat.getNgayKetThuc() == null || giaGanNhat.getNgayKetThuc().isAfter(thoiGianHienTai)) {

					throw new ResponseStatusException(HttpStatus.CONFLICT, "Lịch sử giá có thời gian không hợp lệ");
				}
			}
		}

		// Tạo bản ghi giá mới.
		LichSuGia lichSuGiaMoi = new LichSuGia();

		lichSuGiaMoi.setPhienBan(phienBan);
		lichSuGiaMoi.setGia(giaMoi);
		lichSuGiaMoi.setNgayBatDau(thoiGianHienTai);
		lichSuGiaMoi.setNgayKetThuc(null);

		LichSuGia ketQua = lichSuGiaRepository.saveAndFlush(lichSuGiaMoi);

		return chuyenSangDTO(ketQua);
	}

	/**
	 * Kiểm tra dữ liệu yêu cầu cập nhật giá.
	 */
	private void kiemTraDuLieu(GiaBanRequestDTO request) {

		if (request == null || request.getMaPB() == null || request.getMaPB() <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã phiên bản không hợp lệ");
		}

		BigDecimal gia = request.getGia();

		if (gia == null || gia.compareTo(BigDecimal.ZERO) <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giá bán phải lớn hơn 0");
		}

		BigDecimal giaChuanHoa = gia.stripTrailingZeros();

		if (giaChuanHoa.scale() > 2 || giaChuanHoa.precision() - giaChuanHoa.scale() > 13) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giá bán vượt quá định dạng DECIMAL(15,2)");
		}
	}

	/**
	 * Kiểm tra phiên bản có tồn tại hay không.
	 */
	private void kiemTraPhienBanTonTai(Integer maPB) {

		if (maPB == null || maPB <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã phiên bản không hợp lệ");
		}

		if (!phienBanRepository.existsById(maPB)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiên bản sản phẩm");
		}
	}

	/**
	 * Kiểm tra tham số phân trang.
	 */
	private void kiemTraPhanTrang(int page, int size) {

		if (page < 0 || size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tham số phân trang không hợp lệ");
		}
	}

	/**
	 * Chuyển Entity sang ResponseDTO.
	 */
	private GiaBanResponseDTO chuyenSangDTO(LichSuGia lichSuGia) {

		GiaBanResponseDTO dto = new GiaBanResponseDTO();

		PhienBan phienBan = lichSuGia.getPhienBan();

		dto.setMaLSG(lichSuGia.getMaLSG());
		dto.setMaPB(phienBan.getMaPB());

		dto.setMaSP(phienBan.getSanPham().getMaSP());

		dto.setTenSP(phienBan.getSanPham().getTenSP());

		dto.setSku(phienBan.getSku());
		dto.setGia(lichSuGia.getGia());

		dto.setNgayBatDau(lichSuGia.getNgayBatDau());

		dto.setNgayKetThuc(lichSuGia.getNgayKetThuc());

		LocalDateTime now = LocalDateTime.now();

		dto.setDangApDung(!lichSuGia.getNgayBatDau().isAfter(now)
				&& (lichSuGia.getNgayKetThuc() == null || lichSuGia.getNgayKetThuc().isAfter(now)));

		return dto;
	}
}
