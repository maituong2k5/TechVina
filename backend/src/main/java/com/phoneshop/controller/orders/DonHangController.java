
package com.phoneshop.controller.orders;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.DatHangRequestDTO;
import com.phoneshop.dto.DatHangResponseDTO;
import com.phoneshop.dto.DonHangDetailDTO;
import com.phoneshop.dto.DonHangSummaryDTO;
import com.phoneshop.service.DonHangService;

/**
 * Controller xử lý API đặt hàng COD.
 */
@RestController
@RequestMapping("/api/don-hang")
public class DonHangController {

	private final DonHangService donHangService;

	public DonHangController(DonHangService donHangService) {
		this.donHangService = donHangService;
	}

	/**
	 * API đặt hàng với phương thức thanh toán COD.
	 *
	 * Cognito Sub được lấy từ JWT đã xác thực, không nhận mã khách hàng từ
	 * Frontend.
	 */
	@PostMapping
	public ResponseEntity<DatHangResponseDTO> datHang(@RequestBody DatHangRequestDTO request,
			@AuthenticationPrincipal Jwt jwt) {

		if (jwt == null) {
			throw new org.springframework.security.access.AccessDeniedException("Khách hàng chưa được xác thực");
		}

		// Lấy Cognito Sub từ JWT đã xác thực.
		String cognitoSub = jwt.getSubject();

		// Xử lý đặt hàng trong DonHangService.
		DatHangResponseDTO ketQua = donHangService.datHang(request, cognitoSub);

		// Trả về HTTP 201 Created khi đặt hàng thành công.
		return ResponseEntity.status(HttpStatus.CREATED).body(ketQua);
	}

	/**
	 * Lấy danh sách đơn hàng của khách hàng đang đăng nhập.
	 */
	@GetMapping
	public ResponseEntity<List<DonHangSummaryDTO>> layDanhSachDonHang(@AuthenticationPrincipal Jwt jwt) {

		if (jwt == null) {
			throw new org.springframework.security.access.AccessDeniedException("Khách hàng chưa được xác thực");
		}

		// Xác định khách hàng từ Cognito JWT.
		String cognitoSub = jwt.getSubject();

		// Lấy danh sách đơn hàng của khách hàng hiện tại.
		List<DonHangSummaryDTO> danhSachDonHang = donHangService.layDanhSachDonHang(cognitoSub);

		return ResponseEntity.ok(danhSachDonHang);
	}

	/**
	 * Lấy chi tiết một đơn hàng của khách hàng đang đăng nhập.
	 */
	@GetMapping("/{maDH}")
	public ResponseEntity<DonHangDetailDTO> layChiTietDonHang(@PathVariable Integer maDH,
			@AuthenticationPrincipal Jwt jwt) {

		if (jwt == null) {
			throw new org.springframework.security.access.AccessDeniedException("Khách hàng chưa được xác thực");
		}

		// Xác định khách hàng từ Cognito JWT.
		String cognitoSub = jwt.getSubject();

		// Service kiểm tra quyền sở hữu trước khi trả dữ liệu.
		DonHangDetailDTO chiTietDonHang = donHangService.layChiTietDonHang(maDH, cognitoSub);

		return ResponseEntity.ok(chiTietDonHang);
	}

}
