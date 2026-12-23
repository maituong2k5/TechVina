
package com.phoneshop.service;

import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.DieuChinhTonKhoRequestDTO;
import com.phoneshop.dto.NhapKhoRequestDTO;
import com.phoneshop.dto.TonKhoRequestDTO;
import com.phoneshop.dto.TonKhoResponseDTO;
import com.phoneshop.entity.Kho;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.entity.TonKho;
import com.phoneshop.repository.KhoRepository;
import com.phoneshop.repository.PhienBanRepository;
import com.phoneshop.repository.TonKhoRepository;

/**
 * Service quản lý tồn kho dành cho ADMIN và STAFF.
 */
@Service
@Transactional(readOnly = true)
public class AdminTonKhoService {

	private final TonKhoRepository tonKhoRepository;
	private final KhoRepository khoRepository;
	private final PhienBanRepository phienBanRepository;

	public AdminTonKhoService(TonKhoRepository tonKhoRepository, KhoRepository khoRepository,
			PhienBanRepository phienBanRepository) {

		this.tonKhoRepository = tonKhoRepository;
		this.khoRepository = khoRepository;
		this.phienBanRepository = phienBanRepository;
	}

	/**
	 * Lấy danh sách tồn kho, hỗ trợ tìm kiếm, lọc dữ liệu và phân trang.
	 */
	public Page<TonKhoResponseDTO> layDanhSachTonKho(String keyword, Integer maKho, Integer maPB, Integer maSP,
			Integer soLuongMin, Integer soLuongMax, int page, int size) {

		kiemTraPhanTrang(page, size);

		if (soLuongMin != null && soLuongMin < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng tối thiểu không được âm");
		}

		if (soLuongMax != null && soLuongMax < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng tối đa không được âm");
		}

		if (soLuongMin != null && soLuongMax != null && soLuongMin > soLuongMax) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Số lượng tối thiểu không được lớn hơn số lượng tối đa");
		}

		if (keyword != null) {
			keyword = keyword.trim();

			if (keyword.isEmpty()) {
				keyword = null;
			}
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maTonKho"));

		return tonKhoRepository.timKiemTonKhoQuanLy(keyword, maKho, maPB, maSP, soLuongMin, soLuongMax, pageable)
				.map(this::chuyenSangDTO);
	}

	/**
	 * Lấy chi tiết một bản ghi tồn kho.
	 */
	public TonKhoResponseDTO layChiTietTonKho(Integer maTonKho) {

		kiemTraMaHopLe(maTonKho, "Mã tồn kho");

		TonKho tonKho = tonKhoRepository.findById(maTonKho)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bản ghi tồn kho"));

		return chuyenSangDTO(tonKho);
	}

	/**
	 * Lấy tồn kho của một phiên bản tại tất cả các kho hàng.
	 */
	public List<TonKhoResponseDTO> layTonKhoTheoPhienBan(Integer maPB) {

		kiemTraMaHopLe(maPB, "Mã phiên bản");

		if (!phienBanRepository.existsById(maPB)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiên bản sản phẩm");
		}

		return tonKhoRepository.findByPhienBan_MaPBOrderByMaTonKhoAsc(maPB).stream().map(this::chuyenSangDTO).toList();
	}

	/**
	 * Thiết lập tồn kho ban đầu cho một phiên bản tại một kho hàng.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TonKhoResponseDTO themTonKho(TonKhoRequestDTO request) {

		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin tồn kho không được để trống");
		}

		kiemTraMaHopLe(request.getMaKho(), "Mã kho");

		kiemTraMaHopLe(request.getMaPB(), "Mã phiên bản");

		kiemTraSoLuongTon(request.getSoLuongTon());

		Kho kho = khoRepository.findById(request.getMaKho())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy kho hàng"));

		// Khóa phiên bản để hạn chế việc nhiều
		// nhân viên cùng tạo bản ghi tồn kho.
		PhienBan phienBan = phienBanRepository.findByMaPBForUpdate(request.getMaPB()).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiên bản sản phẩm"));

		// Kiểm tra trùng tổ hợp kho và phiên bản.
		if (tonKhoRepository.existsByKho_MaKhoAndPhienBan_MaPB(request.getMaKho(), request.getMaPB())) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Phiên bản đã có bản ghi tồn kho tại kho này");
		}

		TonKho tonKho = new TonKho();

		tonKho.setKho(kho);
		tonKho.setPhienBan(phienBan);
		tonKho.setSoLuongTon(request.getSoLuongTon());

		TonKho ketQua = tonKhoRepository.saveAndFlush(tonKho);

		return chuyenSangDTO(ketQua);
	}

	/**
	 * Nhập thêm hàng vào bản ghi tồn kho.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TonKhoResponseDTO nhapKho(Integer maTonKho, NhapKhoRequestDTO request) {

		if (request == null || request.getSoLuongNhap() == null || request.getSoLuongNhap() <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng nhập phải lớn hơn 0");
		}

		// Khóa bản ghi trước khi đọc và cập nhật.
		TonKho tonKho = khoaTonKho(maTonKho);

		kiemTraDuLieuTonKho(tonKho);

		// Sử dụng long để kiểm tra tràn Integer.
		long soLuongMoi = (long) tonKho.getSoLuongTon() + request.getSoLuongNhap();

		if (soLuongMoi > Integer.MAX_VALUE) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng tồn vượt quá giới hạn cho phép");
		}

		tonKho.setSoLuongTon((int) soLuongMoi);

		TonKho ketQua = tonKhoRepository.saveAndFlush(tonKho);

		return chuyenSangDTO(ketQua);
	}

	/**
	 * Điều chỉnh tồn kho theo số lượng kiểm kê.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public TonKhoResponseDTO dieuChinhTonKho(Integer maTonKho, DieuChinhTonKhoRequestDTO request) {

		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin điều chỉnh không được để trống");
		}

		kiemTraSoLuongTon(request.getSoLuongTon());

		kiemTraSoLuongTon(request.getSoLuongTonHienTai());

		// Khóa bản ghi trước khi điều chỉnh.
		TonKho tonKho = khoaTonKho(maTonKho);

		kiemTraDuLieuTonKho(tonKho);

		// Kiểm tra dữ liệu mà nhân viên nhìn thấy
		// có còn khớp với dữ liệu trong MySQL.
		if (!Objects.equals(tonKho.getSoLuongTon(), request.getSoLuongTonHienTai())) {

			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Tồn kho đã thay đổi. " + "Vui lòng tải lại dữ liệu " + "và kiểm tra trước khi điều chỉnh");
		}

		// Không cần ghi lại nếu số lượng không đổi.
		if (Objects.equals(tonKho.getSoLuongTon(), request.getSoLuongTon())) {

			return chuyenSangDTO(tonKho);
		}

		tonKho.setSoLuongTon(request.getSoLuongTon());

		TonKho ketQua = tonKhoRepository.saveAndFlush(tonKho);

		return chuyenSangDTO(ketQua);
	}

	/**
	 * Khóa bản ghi tồn kho bằng PESSIMISTIC_WRITE.
	 */
	private TonKho khoaTonKho(Integer maTonKho) {

		kiemTraMaHopLe(maTonKho, "Mã tồn kho");

		return tonKhoRepository.findByMaTonKhoForUpdate(maTonKho)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bản ghi tồn kho"));
	}

	/**
	 * Kiểm tra mã định danh.
	 */
	private void kiemTraMaHopLe(Integer ma, String tenTruong) {

		if (ma == null || ma <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, tenTruong + " phải lớn hơn 0");
		}
	}

	/**
	 * Kiểm tra số lượng tồn do Frontend gửi lên.
	 */
	private void kiemTraSoLuongTon(Integer soLuongTon) {

		if (soLuongTon == null || soLuongTon < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng tồn không được để trống hoặc âm");
		}
	}

	/**
	 * Kiểm tra dữ liệu tồn kho đang lưu trong MySQL.
	 */
	private void kiemTraDuLieuTonKho(TonKho tonKho) {

		if (tonKho.getSoLuongTon() == null || tonKho.getSoLuongTon() < 0) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Dữ liệu tồn kho hiện tại không hợp lệ");
		}
	}

	/**
	 * Kiểm tra tham số phân trang.
	 */
	private void kiemTraPhanTrang(int page, int size) {

		if (page < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số trang không được âm");
		}

		if (size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kích thước trang phải từ 1 đến 100");
		}
	}

	/**
	 * Chuyển Entity TonKho sang ResponseDTO.
	 */
	private TonKhoResponseDTO chuyenSangDTO(TonKho tonKho) {

		TonKhoResponseDTO dto = new TonKhoResponseDTO();

		dto.setMaTonKho(tonKho.getMaTonKho());

		dto.setMaKho(tonKho.getKho().getMaKho());

		dto.setTenKho(tonKho.getKho().getTenKho());

		dto.setDiaChi(tonKho.getKho().getDiaChi());

		dto.setMaPB(tonKho.getPhienBan().getMaPB());

		dto.setSku(tonKho.getPhienBan().getSku());

		dto.setMaSP(tonKho.getPhienBan().getSanPham().getMaSP());

		dto.setTenSP(tonKho.getPhienBan().getSanPham().getTenSP());

		dto.setSoLuongTon(tonKho.getSoLuongTon());

		return dto;
	}
}
