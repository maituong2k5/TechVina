package com.phoneshop.service;

import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Service quản lý JWT nội bộ của TechVina.
 *
 * Chỉ khởi tạo khi app.auth.mode=local. Không khởi tạo khi sử dụng AWS Cognito.
 */
@Service
@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = false)
public class JwtService {

	// Khóa bí mật dùng để ký và xác thực JWT
	private final SecretKey secretKey;

	// Thời hạn Access Token tính bằng milliseconds
	private final long expiration;

	/**
	 * Constructor Injection.
	 */
	public JwtService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expiration) {

		this.secretKey = taoSecretKey(secret);
		this.expiration = expiration;

		if (expiration <= 0) {

			throw new IllegalStateException("Thời hạn JWT phải lớn hơn 0");
		}
	}

	// ================= TẠO ACCESS TOKEN =================

	/**
	 * Tạo Access Token chứa thông tin tài khoản và vai trò của người dùng.
	 */
	public String taoAccessToken(Integer maTaiKhoan, String email, String vaiTro) {

		long thoiGianHienTai = System.currentTimeMillis();

		return Jwts.builder()

				// Email của tài khoản
				.subject(email)

				// Mã tài khoản
				.claim("maTaiKhoan", maTaiKhoan)

				// Vai trò ADMIN, STAFF hoặc CUSTOMER
				.claim("vaiTro", vaiTro)

				// Thời điểm phát hành
				.issuedAt(new Date(thoiGianHienTai))

				// Thời điểm hết hạn
				.expiration(new Date(thoiGianHienTai + expiration))

				// Ký JWT bằng HS256
				.signWith(secretKey, Jwts.SIG.HS256)

				.compact();
	}

	// ================= TRÍCH XUẤT EMAIL =================

	/**
	 * Lấy email từ Access Token.
	 */
	public String trichXuatEmail(String token) {

		Claims claims = layClaims(token);

		return claims.getSubject();
	}

	// ================= KIỂM TRA TOKEN =================

	/**
	 * Kiểm tra tính hợp lệ của JWT nội bộ.
	 */
	public boolean kiemTraTokenHopLe(String token) {

		if (token == null || token.isBlank()) {
			return false;
		}

		try {

			layClaims(token);

			return true;

		} catch (JwtException | IllegalArgumentException exception) {

			return false;
		}
	}

	// ================= TRÍCH XUẤT MÃ TÀI KHOẢN =================

	/**
	 * Lấy mã tài khoản từ JWT.
	 */
	public Integer trichXuatMaTaiKhoan(String token) {

		Claims claims = layClaims(token);

		return claims.get("maTaiKhoan", Integer.class);
	}

	// ================= TRÍCH XUẤT VAI TRÒ =================

	/**
	 * Lấy vai trò người dùng từ JWT.
	 */
	public String trichXuatVaiTro(String token) {

		Claims claims = layClaims(token);

		return claims.get("vaiTro", String.class);
	}

	// ================= ĐỌC CLAIMS =================

	/**
	 * Xác thực chữ ký và lấy thông tin trong JWT.
	 */
	private Claims layClaims(String token) {

		return Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token).getPayload();
	}

	// ================= KHỞI TẠO SECRET KEY =================

	/**
	 * Chuyển chuỗi Base64 thành SecretKey.
	 */
	private SecretKey taoSecretKey(String secret) {

		if (secret == null || secret.isBlank()) {

			throw new IllegalStateException("JWT_SECRET chưa được cấu hình");
		}

		try {

			byte[] keyBytes = Base64.getDecoder().decode(secret);

			return Keys.hmacShaKeyFor(keyBytes);

		} catch (IllegalArgumentException exception) {

			throw new IllegalStateException("JWT_SECRET không đúng định dạng Base64", exception);
		}
	}
}