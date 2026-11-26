
package com.phoneshop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.DatHangRequestDTO;
import com.phoneshop.dto.DatHangResponseDTO;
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

}
