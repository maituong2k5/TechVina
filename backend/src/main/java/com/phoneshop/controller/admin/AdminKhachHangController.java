package com.phoneshop.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.AdminDonHangSummaryDTO;
import com.phoneshop.dto.CapNhatTrangThaiKhachHangRequestDTO;
import com.phoneshop.dto.KhachHangResponseDTO;
import com.phoneshop.service.AdminKhachHangService;
import com.phoneshop.service.AdminKhachHangService.KetQuaCapNhatTrangThai;

import jakarta.validation.Valid;

/**
 * Controller cung cấp API quản lý khách hàng dành cho ADMIN.
 */
@RestController
@RequestMapping("/api/admin/customers")
public class AdminKhachHangController {

	private final AdminKhachHangService adminKhachHangService;

	// Constructor injection.
	public AdminKhachHangController(AdminKhachHangService adminKhachHangService) {

		this.adminKhachHangService = adminKhachHangService;
	}

	// ==================== DANH SÁCH KHÁCH HÀNG ====================

	/**
	 * GET /api/admin/customers
	 *
	 * Hỗ trợ tìm kiếm, lọc và phân trang.
	 */
	@GetMapping
	public ResponseEntity<PagedModel<KhachHangResponseDTO>> layDanhSachKhachHang(

			@RequestParam(required = false) String keyword,

			@RequestParam(required = false) Boolean trangThai,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		Page<KhachHangResponseDTO> ketQua = adminKhachHangService.layDanhSachKhachHang(keyword, trangThai, page, size);

		return ResponseEntity.ok(new PagedModel<>(ketQua));
	}

	// ==================== CHI TIẾT KHÁCH HÀNG ====================

	/**
	 * GET /api/admin/customers/{id}
	 */
	@GetMapping("/{id}")
	public ResponseEntity<KhachHangResponseDTO> layChiTietKhachHang(@PathVariable("id") Integer maKH) {

		return ResponseEntity.ok(adminKhachHangService.layChiTietKhachHang(maKH));
	}

	// ==================== LỊCH SỬ MUA HÀNG ====================

	/**
	 * GET /api/admin/customers/{id}/orders
	 */
	@GetMapping("/{id}/orders")
	public ResponseEntity<PagedModel<AdminDonHangSummaryDTO>> layLichSuMuaHang(

			@PathVariable("id") Integer maKH,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		Page<AdminDonHangSummaryDTO> ketQua = adminKhachHangService.layLichSuMuaHang(maKH, page, size);

		return ResponseEntity.ok(new PagedModel<>(ketQua));
	}

	// ==================== CẬP NHẬT TRẠNG THÁI ====================

	/**
	 * PATCH /api/admin/customers/{id}/status
	 *
	 * Khóa hoặc mở khóa tài khoản khách hàng.
	 */
	@PatchMapping("/{id}/status")
	public ResponseEntity<KetQuaCapNhatTrangThai> capNhatTrangThaiKhachHang(

			@PathVariable("id") Integer maKH,

			@Valid @RequestBody CapNhatTrangThaiKhachHangRequestDTO request) {

		return ResponseEntity.ok(adminKhachHangService.capNhatTrangThaiKhachHang(maKH, request));
	}
}