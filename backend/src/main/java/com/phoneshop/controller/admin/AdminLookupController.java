
package com.phoneshop.controller.admin;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.LookupResponseDTO;
import com.phoneshop.service.AdminLookupService;

/**
 * Controller cung cấp dữ liệu dùng chung cho các chức năng quản lý sản phẩm và
 * tồn kho.
 *
 * Quyền truy cập: ADMIN và STAFF.
 */
@RestController
@RequestMapping("/api/nhan-vien/lookups")
public class AdminLookupController {

	private final AdminLookupService adminLookupService;

	/**
	 * Constructor Injection.
	 */
	public AdminLookupController(AdminLookupService adminLookupService) {

		this.adminLookupService = adminLookupService;
	}

	/**
	 * Lấy danh sách danh mục đang hoạt động.
	 *
	 * GET /api/nhan-vien/lookups/categories
	 */
	@GetMapping("/categories")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachDanhMuc() {

		return ResponseEntity.ok(adminLookupService.layDanhSachDanhMuc());
	}

	/**
	 * Lấy danh sách hãng sản xuất.
	 *
	 * GET /api/nhan-vien/lookups/brands
	 */
	@GetMapping("/brands")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachHang() {

		return ResponseEntity.ok(adminLookupService.layDanhSachHang());
	}

	/**
	 * Lấy danh sách màu sắc.
	 *
	 * GET /api/nhan-vien/lookups/colors
	 */
	@GetMapping("/colors")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachMauSac() {

		return ResponseEntity.ok(adminLookupService.layDanhSachMauSac());
	}

	/**
	 * Lấy danh sách cấu hình RAM và ROM.
	 *
	 * GET /api/nhan-vien/lookups/configurations
	 */
	@GetMapping("/configurations")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachCauHinh() {

		return ResponseEntity.ok(adminLookupService.layDanhSachCauHinh());
	}

	/**
	 * Lấy danh sách thị trường phân phối.
	 *
	 * GET /api/nhan-vien/lookups/markets
	 */
	@GetMapping("/markets")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachThiTruong() {

		return ResponseEntity.ok(adminLookupService.layDanhSachThiTruong());
	}

	/**
	 * Lấy danh sách kho hàng.
	 *
	 * GET /api/nhan-vien/lookups/warehouses
	 */
	@GetMapping("/warehouses")
	public ResponseEntity<List<LookupResponseDTO>> layDanhSachKho() {

		return ResponseEntity.ok(adminLookupService.layDanhSachKho());
	}
}
