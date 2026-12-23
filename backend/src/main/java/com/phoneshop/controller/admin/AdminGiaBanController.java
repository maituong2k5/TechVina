
package com.phoneshop.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.GiaBanRequestDTO;
import com.phoneshop.dto.GiaBanResponseDTO;
import com.phoneshop.service.AdminGiaBanService;

import jakarta.validation.Valid;

/**
 * Controller cung cấp API quản lý giá bán dành cho ADMIN và STAFF.
 */
@RestController
@RequestMapping("/api/nhan-vien/prices")
public class AdminGiaBanController {

	private final AdminGiaBanService adminGiaBanService;

	public AdminGiaBanController(AdminGiaBanService adminGiaBanService) {

		this.adminGiaBanService = adminGiaBanService;
	}

	/**
	 * Lấy danh sách giá bán hiện tại.
	 *
	 * Hỗ trợ tìm kiếm theo tên sản phẩm, SKU, lọc theo mã sản phẩm, mã phiên bản và
	 * phân trang.
	 */
	@GetMapping
	public ResponseEntity<PagedModel<GiaBanResponseDTO>> layDanhSachGiaHienTai(

			@RequestParam(required = false) String keyword,

			@RequestParam(required = false) Integer maSP,

			@RequestParam(required = false) Integer maPB,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		Page<GiaBanResponseDTO> ketQua = adminGiaBanService.layDanhSachGiaHienTai(keyword, maSP, maPB, page, size);

		return ResponseEntity.ok(new PagedModel<>(ketQua));
	}

	/**
	 * Lấy giá bán hiện tại của một phiên bản.
	 */
	@GetMapping("/{maPB}")
	public ResponseEntity<GiaBanResponseDTO> layGiaHienTai(

			@PathVariable Integer maPB) {

		GiaBanResponseDTO ketQua = adminGiaBanService.layGiaHienTai(maPB);

		return ResponseEntity.ok(ketQua);
	}

	/**
	 * Lấy lịch sử thay đổi giá của một phiên bản.
	 */
	@GetMapping("/{maPB}/history")
	public ResponseEntity<PagedModel<GiaBanResponseDTO>> layLichSuGia(

			@PathVariable Integer maPB,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		Page<GiaBanResponseDTO> ketQua = adminGiaBanService.layLichSuGia(maPB, page, size);

		return ResponseEntity.ok(new PagedModel<>(ketQua));
	}

	/**
	 * Thiết lập hoặc cập nhật giá bán.
	 *
	 * Nếu phiên bản chưa có giá: tạo bản ghi giá đầu tiên.
	 *
	 * Nếu phiên bản đã có giá: kết thúc giá cũ và tạo giá mới khi mức giá thay đổi.
	 */
	@PostMapping
	public ResponseEntity<GiaBanResponseDTO> capNhatGiaBan(

			@Valid @RequestBody GiaBanRequestDTO request) {

		GiaBanResponseDTO ketQua = adminGiaBanService.capNhatGiaBan(request);

		return ResponseEntity.ok(ketQua);
	}
}
