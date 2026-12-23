package com.phoneshop.service;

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

import com.phoneshop.dto.AdminDonHangSummaryDTO;
import com.phoneshop.dto.CapNhatTrangThaiKhachHangRequestDTO;
import com.phoneshop.dto.KhachHangResponseDTO;
import com.phoneshop.entity.KhachHang;
import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.NhanVienRepository;

/**
 * Service quản lý khách hàng dành cho ADMIN.
 */
@Service
@Transactional(readOnly = true)
public class AdminKhachHangService {

	private final KhachHangRepository khachHangRepository;

	private final NhanVienRepository nhanVienRepository;

	private final AdminDonHangService adminDonHangService;

	private final CognitoKhachHangAdminService cognitoService;

	// Constructor injection.
	public AdminKhachHangService(KhachHangRepository khachHangRepository, NhanVienRepository nhanVienRepository,
			AdminDonHangService adminDonHangService, CognitoKhachHangAdminService cognitoService) {

		this.khachHangRepository = khachHangRepository;
		this.nhanVienRepository = nhanVienRepository;
		this.adminDonHangService = adminDonHangService;
		this.cognitoService = cognitoService;
	}

	// ==================== KẾT QUẢ CẬP NHẬT ====================

	public record KetQuaCapNhatTrangThai(KhachHangResponseDTO khachHang, Boolean daDongBoCognito, String thongBao) {
	}

	// ==================== DANH SÁCH KHÁCH HÀNG ====================

	/**
	 * Lấy danh sách khách hàng. Hỗ trợ tìm kiếm, lọc trạng thái và phân trang.
	 */
	public Page<KhachHangResponseDTO> layDanhSachKhachHang(String keyword, Boolean trangThai, int page, int size) {

		kiemTraPhanTrang(page, size);

		if (keyword != null) {

			keyword = keyword.trim();

			if (keyword.isEmpty()) {

				keyword = null;

			} else if (keyword.length() > 100) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Từ khóa không được vượt quá 100 ký tự");
			}
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maKH"));

		return khachHangRepository.timKiemKhachHangQuanLy(keyword, trangThai, pageable).map(this::chuyenSangDTO);
	}

	// ==================== CHI TIẾT KHÁCH HÀNG ====================

	/**
	 * Lấy thông tin khách hàng theo mã.
	 */
	public KhachHangResponseDTO layChiTietKhachHang(Integer maKH) {

		KhachHang khachHang = timKhachHang(maKH);

		return chuyenSangDTO(khachHang);
	}

	// ==================== LỊCH SỬ MUA HÀNG ====================

	/**
	 * Lấy danh sách đơn hàng của khách hàng. Tái sử dụng AdminDonHangService từ
	 * bước 8.
	 */
	public Page<AdminDonHangSummaryDTO> layLichSuMuaHang(Integer maKH, int page, int size) {

		kiemTraPhanTrang(page, size);

		// Kiểm tra khách hàng tồn tại.
		timKhachHang(maKH);

		return adminDonHangService.layDanhSachDonHang(null, null, null, maKH, null, null, page, size);
	}

	// ==================== CẬP NHẬT TRẠNG THÁI ====================

	/**
	 * Khóa hoặc mở khóa tài khoản khách hàng.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public KetQuaCapNhatTrangThai capNhatTrangThaiKhachHang(Integer maKH, CapNhatTrangThaiKhachHangRequestDTO request) {

		kiemTraMaKhachHang(maKH);

		if (request == null || request.getTrangThaiHienTai() == null || request.getTrangThai() == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin cập nhật trạng thái không hợp lệ");
		}

		// Khóa bản ghi để tránh nhiều yêu cầu cập nhật đồng thời.
		KhachHang khachHang = khachHangRepository.findByMaKHForUpdate(maKH)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng"));

		// Kiểm tra trạng thái hiện tại.
		if (!Objects.equals(khachHang.getTrangThai(), request.getTrangThaiHienTai())) {

			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Trạng thái khách hàng đã thay đổi. " + "Vui lòng tải lại dữ liệu");
		}

		boolean trangThaiMoi = request.getTrangThai();

		String cognitoSub = khachHang.getCognitoSub();

		boolean daLienKetCognito = cognitoSub != null && !cognitoSub.isBlank();

		// Kiểm tra CognitoSub không thuộc tài khoản nhân viên.
		if (daLienKetCognito && nhanVienRepository.findByCognitoSub(cognitoSub).isPresent()) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Thông tin liên kết tài khoản không hợp lệ");
		}

		// ==================== TÀI KHOẢN CHƯA LIÊN KẾT ====================

		if (!daLienKetCognito) {

			// Chỉ cập nhật MySQL.
			khachHang.setTrangThai(trangThaiMoi);

			KhachHang daLuu = khachHangRepository.saveAndFlush(khachHang);

			return new KetQuaCapNhatTrangThai(chuyenSangDTO(daLuu), null,
					"Đã cập nhật trạng thái MySQL. " + "Khách hàng chưa liên kết Cognito");
		}

		// ==================== KHÓA TÀI KHOẢN ====================

		if (!trangThaiMoi) {

			// Ưu tiên khóa tài khoản trong MySQL.
			khachHang.setTrangThai(false);

			KhachHang daLuu = khachHangRepository.saveAndFlush(khachHang);

			try {

				cognitoService.capNhatTrangThaiKhachHang(cognitoSub, khachHang.getEmail(), false);

			} catch (ResponseStatusException exception) {

				// Vẫn giữ trạng thái khóa trong MySQL
				// nếu đồng bộ Cognito thất bại.
				return new KetQuaCapNhatTrangThai(chuyenSangDTO(daLuu), false,
						"Đã khóa tài khoản trong MySQL, " + "nhưng chưa đồng bộ được với Cognito");
			}

			return new KetQuaCapNhatTrangThai(chuyenSangDTO(daLuu), true, "Khóa tài khoản khách hàng thành công");
		}

		// ==================== MỞ KHÓA TÀI KHOẢN ====================

		// Chỉ mở khóa trong MySQL sau khi Cognito thành công.
		cognitoService.capNhatTrangThaiKhachHang(cognitoSub, khachHang.getEmail(), true);

		khachHang.setTrangThai(true);

		KhachHang daLuu = khachHangRepository.saveAndFlush(khachHang);

		return new KetQuaCapNhatTrangThai(chuyenSangDTO(daLuu), true, "Mở khóa tài khoản khách hàng thành công");
	}

	// ==================== TÌM KHÁCH HÀNG ====================

	private KhachHang timKhachHang(Integer maKH) {

		kiemTraMaKhachHang(maKH);

		return khachHangRepository.timKhachHangTheoMa(maKH)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng"));
	}

	// ==================== KIỂM TRA DỮ LIỆU ====================

	private void kiemTraMaKhachHang(Integer maKH) {

		if (maKH == null || maKH <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã khách hàng phải lớn hơn 0");
		}
	}

	private void kiemTraPhanTrang(int page, int size) {

		if (page < 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số trang không được nhỏ hơn 0");
		}

		if (size < 1 || size > 100) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kích thước trang phải từ 1 đến 100");
		}
	}

	// ==================== CHUYỂN SANG DTO ====================

	private KhachHangResponseDTO chuyenSangDTO(KhachHang khachHang) {

		KhachHangResponseDTO dto = new KhachHangResponseDTO();

		dto.setMaKH(khachHang.getMaKH());
		dto.setHoTen(khachHang.getHoTen());
		dto.setEmail(khachHang.getEmail());
		dto.setSoDienThoai(khachHang.getSoDienThoai());
		dto.setNgaySinh(khachHang.getNgaySinh());
		dto.setGioiTinh(khachHang.getGioiTinh());
		dto.setTrangThai(khachHang.getTrangThai());

		if (khachHang.getVaiTro() != null) {

			dto.setMaVaiTro(khachHang.getVaiTro().getMaVaiTro());

			dto.setTenVaiTro(khachHang.getVaiTro().getTenVaiTro());
		}

		dto.setDaLienKetCognito(khachHang.getCognitoSub() != null && !khachHang.getCognitoSub().isBlank());

		return dto;
	}
}