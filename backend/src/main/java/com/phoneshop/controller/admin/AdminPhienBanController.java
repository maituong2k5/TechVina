
package com.phoneshop.controller.admin;

import org.springframework.data.web.PagedModel;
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

import com.phoneshop.dto.PhienBanRequestDTO;
import com.phoneshop.dto.PhienBanResponseDTO;
import com.phoneshop.service.AdminPhienBanService;

/**
 * API quản lý phiên bản sản phẩm dành cho ADMIN và STAFF.
 */
@RestController
@RequestMapping("/api/nhan-vien/variants")
public class AdminPhienBanController {

	private final AdminPhienBanService adminPhienBanService;

	public AdminPhienBanController(AdminPhienBanService adminPhienBanService) {

		this.adminPhienBanService = adminPhienBanService;
	}

	/**
	 * 1. Lấy danh sách, tìm kiếm, lọc và phân trang phiên bản sản phẩm.
	 */
	@GetMapping
	public ResponseEntity<PagedModel<PhienBanResponseDTO>> layDanhSachPhienBan(

			@RequestParam(required = false) String keyword,

			@RequestParam(required = false) Integer maSP,

			@RequestParam(required = false) Integer maCHDL,

			@RequestParam(required = false) Integer maMauSac,

			@RequestParam(required = false) Integer maThiTruong,

			@RequestParam(required = false) Boolean noiBat,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		return ResponseEntity.ok(new PagedModel<>(adminPhienBanService.layDanhSachPhienBan(keyword, maSP, maCHDL,
				maMauSac, maThiTruong, noiBat, page, size)));
	}

	/**
	 * 2. Lấy chi tiết phiên bản theo mã.
	 */
	@GetMapping("/{maPB}")
	public ResponseEntity<PhienBanResponseDTO> layChiTietPhienBan(@PathVariable Integer maPB) {

		return ResponseEntity.ok(adminPhienBanService.layChiTietPhienBan(maPB));
	}

	/**
	 * 3. Thêm phiên bản sản phẩm mới.
	 */
	@PostMapping
	public ResponseEntity<PhienBanResponseDTO> themPhienBan(@RequestBody PhienBanRequestDTO request) {

		return ResponseEntity.status(HttpStatus.CREATED).body(adminPhienBanService.themPhienBan(request));
	}

	/**
	 * 4. Cập nhật thông tin phiên bản sản phẩm.
	 */
	@PutMapping("/{maPB}")
	public ResponseEntity<PhienBanResponseDTO> capNhatPhienBan(@PathVariable Integer maPB,
			@RequestBody PhienBanRequestDTO request) {

		return ResponseEntity.ok(adminPhienBanService.capNhatPhienBan(maPB, request));
	}

	/**
	 * 5. Cập nhật trạng thái nổi bật của phiên bản.
	 */
	@PatchMapping("/{maPB}/featured")
	public ResponseEntity<PhienBanResponseDTO> capNhatNoiBat(@PathVariable Integer maPB, @RequestParam Boolean noiBat) {

		return ResponseEntity.ok(adminPhienBanService.capNhatNoiBat(maPB, noiBat));
	}
}
