
package com.phoneshop.controller.orders;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.CapNhatTrangThaiDonHangRequestDTO;
import com.phoneshop.dto.PhanTrangResponseDTO;
import com.phoneshop.dto.StaffDonHangDTO;
import com.phoneshop.dto.StaffDonHangDetailDTO;
import com.phoneshop.dto.StaffDonHangThongKeDTO;
import com.phoneshop.service.StaffDonHangService;

import jakarta.validation.Valid;

/**
 * Controller cung cấp API quản lý đơn hàng dành cho nhân viên và quản trị viên.
 */
@RestController
@RequestMapping("/api/nhan-vien/don-hang")
public class StaffDonHangController {

	private final StaffDonHangService staffDonHangService;

	public StaffDonHangController(StaffDonHangService staffDonHangService) {

		this.staffDonHangService = staffDonHangService;
	}

	/**
	 * Lấy danh sách tất cả đơn hàng.
	 */
	@GetMapping
	public ResponseEntity<List<StaffDonHangDTO>> layDanhSachDonHang(@AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity.ok(staffDonHangService.layDanhSachDonHang(jwt.getSubject()));
	}

	/**
	 * Tìm kiếm, lọc và phân trang đơn hàng.
	 */
	@GetMapping("/tim-kiem")
	public ResponseEntity<PhanTrangResponseDTO<StaffDonHangDTO>> timKiemDonHang(
			@RequestParam(name = "keyword", defaultValue = "") String keyword,
			@RequestParam(name = "maTrangThai", required = false) Integer maTrangThai,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "10") int size, @AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity
				.ok(staffDonHangService.timKiemDonHang(keyword, maTrangThai, page, size, jwt.getSubject()));
	}

	/**
	 * Lấy thông tin chi tiết đơn hàng.
	 */
	@GetMapping("/{maDH}")
	public ResponseEntity<StaffDonHangDetailDTO> layChiTietDonHang(@PathVariable("maDH") Integer maDH,
			@AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity.ok(staffDonHangService.layChiTietDonHang(maDH, jwt.getSubject()));
	}

	/**
	 * Cập nhật trạng thái đơn hàng.
	 */
	@PatchMapping("/{maDH}/trang-thai")
	public ResponseEntity<StaffDonHangDTO> capNhatTrangThaiDonHang(@PathVariable("maDH") Integer maDH,
			@Valid @RequestBody CapNhatTrangThaiDonHangRequestDTO request, @AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity.ok(staffDonHangService.capNhatTrangThaiDonHang(maDH, request, jwt.getSubject()));
	}

	/**
	 * Hủy đơn hàng và hoàn trả tồn kho.
	 */
	@PatchMapping("/{maDH}/huy")
	public ResponseEntity<StaffDonHangDTO> huyDonHang(@PathVariable("maDH") Integer maDH,
			@AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity.ok(staffDonHangService.huyDonHang(maDH, jwt.getSubject()));
	}

	/**
	 * API thống kê số lượng đơn hàng dành cho STAFF và ADMIN.
	 */
	@GetMapping("/thong-ke")
	public ResponseEntity<StaffDonHangThongKeDTO> thongKeDonHang(@AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity.ok(staffDonHangService.thongKeDonHang(jwt.getSubject()));
	}
}
