
package com.phoneshop.controller.admin;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.AdminDonHangDetailDTO;
import com.phoneshop.dto.AdminDonHangSummaryDTO;
import com.phoneshop.dto.CapNhatThanhToanRequestDTO;
import com.phoneshop.dto.CapNhatTrangThaiDonHangRequestDTO;
import com.phoneshop.dto.LookupResponseDTO;
import com.phoneshop.service.AdminDonHangService;

import jakarta.validation.Valid;

/**
 * Controller cung cấp API quản lý đơn hàng dành cho ADMIN và STAFF.
 */
@RestController
@RequestMapping("/api/nhan-vien/orders")
public class AdminDonHangController {

	private final AdminDonHangService adminDonHangService;

	// Constructor injection.
	public AdminDonHangController(AdminDonHangService adminDonHangService) {

		this.adminDonHangService = adminDonHangService;
	}

	// ==================== DANH SÁCH ĐƠN HÀNG ====================

	@GetMapping
	public ResponseEntity<PagedModel<AdminDonHangSummaryDTO>> layDanhSachDonHang(

			@RequestParam(required = false) String keyword,

			@RequestParam(required = false) Integer maDH,

			@RequestParam(required = false) Integer maTrangThai,

			@RequestParam(required = false) Integer maKH,

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime tuNgay,

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime denNgay,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		Page<AdminDonHangSummaryDTO> ketQua = adminDonHangService.layDanhSachDonHang(keyword, maDH, maTrangThai, maKH,
				tuNgay, denNgay, page, size);

		return ResponseEntity.ok(new PagedModel<>(ketQua));
	}

	// ==================== CHI TIẾT ĐƠN HÀNG ====================

	@GetMapping("/{maDH}")
	public ResponseEntity<AdminDonHangDetailDTO> layChiTietDonHang(@PathVariable Integer maDH) {

		return ResponseEntity.ok(adminDonHangService.layChiTietDonHang(maDH));
	}

	// ==================== DANH SÁCH TRẠNG THÁI ====================

	@GetMapping("/statuses")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachTrangThai() {

		return ResponseEntity.ok(adminDonHangService.layDanhSachTrangThai());
	}

	// ==================== CẬP NHẬT TRẠNG THÁI ====================

	@PatchMapping("/{maDH}/status")
	public ResponseEntity<AdminDonHangDetailDTO> capNhatTrangThaiDonHang(

			@PathVariable Integer maDH,

			@Valid @RequestBody CapNhatTrangThaiDonHangRequestDTO request) {

		return ResponseEntity.ok(adminDonHangService.capNhatTrangThaiDonHang(maDH, request));
	}

	// ==================== CẬP NHẬT THANH TOÁN ====================

	@PatchMapping("/{maDH}/payment")
	public ResponseEntity<AdminDonHangDetailDTO> capNhatThanhToan(

			@PathVariable Integer maDH,

			@Valid @RequestBody CapNhatThanhToanRequestDTO request) {

		return ResponseEntity.ok(adminDonHangService.capNhatThanhToan(maDH, request));
	}
}
