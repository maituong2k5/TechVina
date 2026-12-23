package com.phoneshop.controller.account;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.DangKyKhachHangRequestDTO;
import com.phoneshop.dto.DangKyKhachHangResponseDTO;
import com.phoneshop.dto.DangNhapRequestDTO;
import com.phoneshop.dto.DangNhapResponseDTO;
import com.phoneshop.exception.InvalidCredentialsException;
import com.phoneshop.service.AuthService;

import jakarta.validation.Valid;

/**
 * Controller xử lý xác thực JWT nội bộ.
 *
 * Chỉ được khởi tạo khi app.auth.mode=local. Không khởi tạo khi sử dụng AWS
 * Cognito.
 */
@RestController
@RequestMapping("/api/auth")
@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = false)
public class AuthController {

	private final AuthService authService;

	// Thời hạn Refresh Token
	private final long refreshExpiration;

	// Cấu hình bảo mật Cookie
	private final boolean cookieSecure;

	/**
	 * Constructor Injection.
	 */
	public AuthController(AuthService authService, @Value("${jwt.refresh-expiration}") long refreshExpiration,
			@Value("${app.cookie.secure:false}") boolean cookieSecure) {

		this.authService = authService;
		this.refreshExpiration = refreshExpiration;
		this.cookieSecure = cookieSecure;
	}

	// ================= TẠO REFRESH TOKEN COOKIE =================

	private ResponseCookie taoRefreshTokenCookie(String refreshToken) {

		return ResponseCookie.from("refreshToken", refreshToken).httpOnly(true).secure(cookieSecure).path("/api/auth")
				.maxAge(Duration.ofMillis(refreshExpiration)).sameSite("Lax").build();
	}

	// ================= ĐĂNG KÝ =================

	/**
	 * Đăng ký tài khoản khách hàng nội bộ.
	 */
	@PostMapping("/register")
	public ResponseEntity<DangKyKhachHangResponseDTO> dangKyKhachHang(
			@Valid @RequestBody DangKyKhachHangRequestDTO request) {

		DangKyKhachHangResponseDTO response = authService.dangKyKhachHang(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	// ================= ĐĂNG NHẬP =================

	/**
	 * Đăng nhập bằng tài khoản nội bộ.
	 */
	@PostMapping("/login")
	public ResponseEntity<DangNhapResponseDTO> dangNhap(@Valid @RequestBody DangNhapRequestDTO request) {

		DangNhapResponseDTO response = authService.dangNhap(request);

		ResponseCookie refreshTokenCookie = taoRefreshTokenCookie(response.getRefreshToken());

		return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString()).body(response);
	}

	// ================= LÀM MỚI TOKEN =================

	/**
	 * Cấp lại Access Token bằng Refresh Token.
	 */
	@PostMapping("/refresh")
	public ResponseEntity<DangNhapResponseDTO> lamMoiToken(
			@CookieValue(name = "refreshToken", required = false) String refreshTokenGoc) {

		if (refreshTokenGoc == null || refreshTokenGoc.isBlank()) {

			throw new InvalidCredentialsException("Không tìm thấy Refresh Token.");
		}

		DangNhapResponseDTO response = authService.lamMoiToken(refreshTokenGoc);

		ResponseCookie refreshTokenCookie = taoRefreshTokenCookie(response.getRefreshToken());

		return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString()).body(response);
	}

	// ================= ĐĂNG XUẤT =================

	/**
	 * Đăng xuất và xóa Refresh Token Cookie.
	 */
	@PostMapping("/logout")
	public ResponseEntity<Void> dangXuat(@CookieValue(name = "refreshToken", required = false) String refreshTokenGoc) {

		authService.dangXuat(refreshTokenGoc);

		ResponseCookie cookieXoaRefreshToken = ResponseCookie.from("refreshToken", "").httpOnly(true)
				.secure(cookieSecure).path("/api/auth").maxAge(Duration.ZERO).sameSite("Lax").build();

		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookieXoaRefreshToken.toString()).build();
	}
}