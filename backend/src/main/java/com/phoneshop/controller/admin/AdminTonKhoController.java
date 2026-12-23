
package com.phoneshop.controller.admin;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.DieuChinhTonKhoRequestDTO;
import com.phoneshop.dto.NhapKhoRequestDTO;
import com.phoneshop.dto.TonKhoRequestDTO;
import com.phoneshop.dto.TonKhoResponseDTO;
import com.phoneshop.service.AdminTonKhoService;

import jakarta.validation.Valid;

/**
 * Controller cung cấp API quản lý tồn kho dành cho ADMIN và STAFF.
 */
@RestController
@RequestMapping("/api/nhan-vien/inventory")
public class AdminTonKhoController {

	private final AdminTonKhoService adminTonKhoService;

	public AdminTonKhoController(AdminTonKhoService adminTonKhoService) {

		this.adminTonKhoService = adminTonKhoService;
	}

	/**
	 * Lấy danh sách tồn kho. Hỗ trợ tìm kiếm, lọc và phân trang.
	 */
	@GetMapping
	public ResponseEntity<PagedModel<TonKhoResponseDTO>> layDanhSachTonKho(

			@RequestParam(required = false) String keyword,

			@RequestParam(required = false) Integer maKho,

			@RequestParam(required = false) Integer maPB,

			@RequestParam(required = false) Integer maSP,

			@RequestParam(required = false) Integer soLuongMin,

			@RequestParam(required = false) Integer soLuongMax,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size) {

		Page<TonKhoResponseDTO> ketQua = adminTonKhoService.layDanhSachTonKho(keyword, maKho, maPB, maSP, soLuongMin,
				soLuongMax, page, size);

		return ResponseEntity.ok(new PagedModel<>(ketQua));
	}

	/**
	 * Lấy chi tiết một bản ghi tồn kho.
	 */
	@GetMapping("/{maTonKho}")
	public ResponseEntity<TonKhoResponseDTO> layChiTietTonKho(@PathVariable Integer maTonKho) {

		return ResponseEntity.ok(adminTonKhoService.layChiTietTonKho(maTonKho));
	}

	/**
	 * Lấy tồn kho của một phiên bản tại tất cả các kho hàng.
	 */
	@GetMapping("/variants/{maPB}")
	public ResponseEntity<List<TonKhoResponseDTO>> layTonKhoTheoPhienBan(@PathVariable Integer maPB) {

		return ResponseEntity.ok(adminTonKhoService.layTonKhoTheoPhienBan(maPB));
	}

	/**
	 * Thiết lập tồn kho ban đầu cho một phiên bản tại một kho.
	 */
	@PostMapping
	public ResponseEntity<TonKhoResponseDTO> themTonKho(@Valid @RequestBody TonKhoRequestDTO request) {

		TonKhoResponseDTO ketQua = adminTonKhoService.themTonKho(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(ketQua);
	}

	/**
	 * Nhập thêm hàng vào kho.
	 */
	@PatchMapping("/{maTonKho}/import")
	public ResponseEntity<TonKhoResponseDTO> nhapKho(@PathVariable Integer maTonKho,

			@Valid @RequestBody NhapKhoRequestDTO request) {

		return ResponseEntity.ok(adminTonKhoService.nhapKho(maTonKho, request));
	}

	/**
	 * Điều chỉnh số lượng tồn kho theo kết quả kiểm kê thực tế.
	 */
	@PatchMapping("/{maTonKho}/adjust")
	public ResponseEntity<TonKhoResponseDTO> dieuChinhTonKho(@PathVariable Integer maTonKho,

			@Valid @RequestBody DieuChinhTonKhoRequestDTO request) {

		return ResponseEntity.ok(adminTonKhoService.dieuChinhTonKho(maTonKho, request));
	}
}
