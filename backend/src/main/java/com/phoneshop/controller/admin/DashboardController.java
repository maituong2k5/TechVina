package com.phoneshop.controller.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.CanhBaoTonKhoDTO;
import com.phoneshop.dto.DashboardSummaryDTO;
import com.phoneshop.dto.DoanhThuTheoNgayDTO;
import com.phoneshop.dto.SanPhamBanChayDTO;
import com.phoneshop.dto.ThongKeTrangThaiDonHangDTO;
import com.phoneshop.service.DashboardService;

/**
 * Controller cung cấp REST API thống kê Dashboard dành cho ADMIN và STAFF.
 */
@RestController
@RequestMapping("/api/nhan-vien/dashboard")
public class DashboardController {

	private final DashboardService dashboardService;

	// Constructor injection.
	public DashboardController(DashboardService dashboardService) {

		this.dashboardService = dashboardService;
	}

	// ==================== THỐNG KÊ TỔNG QUAN ====================

	/**
	 * GET /api/nhan-vien/dashboard/summary
	 */
	@GetMapping("/summary")
	public ResponseEntity<DashboardSummaryDTO> layThongKeTongQuan(

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,

			@RequestParam(defaultValue = "5") Integer nguongTonThap) {

		return ResponseEntity.ok(dashboardService.layThongKeTongQuan(tuNgay, denNgay, nguongTonThap));
	}

	// ==================== DOANH THU ====================

	/**
	 * GET /api/nhan-vien/dashboard/revenue
	 */
	@GetMapping("/revenue")
	public ResponseEntity<List<DoanhThuTheoNgayDTO>> layDoanhThuTheoNgay(

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {

		return ResponseEntity.ok(dashboardService.layDoanhThuTheoNgay(tuNgay, denNgay));
	}

	// ==================== TRẠNG THÁI ĐƠN HÀNG ====================

	/**
	 * GET /api/nhan-vien/dashboard/order-statuses
	 */
	@GetMapping("/order-statuses")
	public ResponseEntity<List<ThongKeTrangThaiDonHangDTO>> layThongKeTrangThaiDonHang(

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {

		return ResponseEntity.ok(dashboardService.layThongKeTrangThaiDonHang(tuNgay, denNgay));
	}

	// ==================== SẢN PHẨM BÁN CHẠY ====================

	/**
	 * GET /api/nhan-vien/dashboard/top-products
	 */
	@GetMapping("/top-products")
	public ResponseEntity<List<SanPhamBanChayDTO>> laySanPhamBanChay(

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,

			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,

			@RequestParam(defaultValue = "5") Integer gioiHan) {

		return ResponseEntity.ok(dashboardService.laySanPhamBanChay(tuNgay, denNgay, gioiHan));
	}

	// ==================== CẢNH BÁO TỒN KHO ====================

	/**
	 * GET /api/nhan-vien/dashboard/low-stock
	 */
	@GetMapping("/low-stock")
	public ResponseEntity<List<CanhBaoTonKhoDTO>> layCanhBaoTonKho(

			@RequestParam(defaultValue = "5") Integer nguongTonThap,

			@RequestParam(defaultValue = "10") Integer gioiHan) {

		return ResponseEntity.ok(dashboardService.layCanhBaoTonKho(nguongTonThap, gioiHan));
	}
}