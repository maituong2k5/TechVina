package com.phoneshop.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.CapNhatNhanVienRequestDTO;
import com.phoneshop.dto.CapNhatTrangThaiNhanVienRequestDTO;
import com.phoneshop.dto.NhanVienResponseDTO;
import com.phoneshop.dto.TaoNhanVienRequestDTO;
import com.phoneshop.service.AdminNhanVienService;
import com.phoneshop.service.AdminNhanVienService.KetQuaCapNhatTrangThai;
import com.phoneshop.service.AdminNhanVienService.KetQuaTaoNhanVien;

import jakarta.validation.Valid;

/**
 * Controller cung cấp API quản lý nhân viên.
 *
 * Chỉ ADMIN được phép truy cập theo cấu hình Spring Security.
 */
@RestController
@RequestMapping("/api/admin/staff")
public class AdminNhanVienController {

	private final AdminNhanVienService adminNhanVienService;

	// Constructor Injection.
	public AdminNhanVienController(AdminNhanVienService adminNhanVienService) {

		this.adminNhanVienService = adminNhanVienService;
	}

	// ==================== DANH SÁCH NHÂN VIÊN ====================

	/**
	 * Lấy danh sách nhân viên. Hỗ trợ tìm kiếm, lọc trạng thái và phân trang.
	 *
	 * GET /api/admin/staff
	 */
	@GetMapping
	public ResponseEntity<Page<NhanVienResponseDTO>> layDanhSachNhanVien(

			@RequestParam(name = "keyword", required = false) String keyword,

			@RequestParam(name = "trangThai", required = false) Boolean trangThai,

			@RequestParam(name = "page", defaultValue = "0") int page,

			@RequestParam(name = "size", defaultValue = "20") int size) {

		Page<NhanVienResponseDTO> ketQua = adminNhanVienService.layDanhSachNhanVien(keyword, trangThai, page, size);

		return ResponseEntity.ok(ketQua);
	}

	// ==================== CHI TIẾT NHÂN VIÊN ====================

	/**
	 * Lấy thông tin chi tiết nhân viên theo mã.
	 *
	 * GET /api/admin/staff/{id}
	 */
	@GetMapping("/{id}")
	public ResponseEntity<NhanVienResponseDTO> layChiTietNhanVien(

			@PathVariable("id") Integer maNhanVien) {

		NhanVienResponseDTO ketQua = adminNhanVienService.layChiTietNhanVien(maNhanVien);

		return ResponseEntity.ok(ketQua);
	}

	// ==================== TẠO NHÂN VIÊN ====================

	/**
	 * Tạo tài khoản nhân viên trên Cognito và lưu thông tin vào MySQL.
	 *
	 * POST /api/admin/staff
	 */
	@PostMapping
	public ResponseEntity<KetQuaTaoNhanVien> taoNhanVien(

			@Valid @RequestBody TaoNhanVienRequestDTO request) {

		KetQuaTaoNhanVien ketQua = adminNhanVienService.taoNhanVien(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(ketQua);
	}

	// ==================== CẬP NHẬT NHÂN VIÊN ====================

	/**
	 * Cập nhật thông tin cá nhân nhân viên.
	 *
	 * PUT /api/admin/staff/{id}
	 */
	@PutMapping("/{id}")
	public ResponseEntity<NhanVienResponseDTO> capNhatNhanVien(

			@PathVariable("id") Integer maNhanVien,

			@Valid @RequestBody CapNhatNhanVienRequestDTO request) {

		NhanVienResponseDTO ketQua = adminNhanVienService.capNhatNhanVien(maNhanVien, request);

		return ResponseEntity.ok(ketQua);
	}

	// ==================== KHÓA VÀ MỞ KHÓA ====================

	/**
	 * Thay đổi trạng thái tài khoản nhân viên.
	 *
	 * true: Mở khóa. false: Khóa tài khoản.
	 *
	 * PATCH /api/admin/staff/{id}/status
	 */
	@PatchMapping("/{id}/status")
	public ResponseEntity<KetQuaCapNhatTrangThai> capNhatTrangThaiNhanVien(

			@PathVariable("id") Integer maNhanVien,

			@Valid @RequestBody CapNhatTrangThaiNhanVienRequestDTO request) {

		KetQuaCapNhatTrangThai ketQua = adminNhanVienService.capNhatTrangThaiNhanVien(maNhanVien, request);

		return ResponseEntity.ok(ketQua);
	}
}