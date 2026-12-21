package com.phoneshop.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.entity.KhachHang;
import com.phoneshop.entity.NhanVien;
import com.phoneshop.entity.RefreshToken;
import com.phoneshop.exception.InvalidCredentialsException;
import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.NhanVienRepository;
import com.phoneshop.repository.RefreshTokenRepository;

/**
 * Service quản lý Refresh Token nội bộ.
 *
 * Chỉ hoạt động khi app.auth.mode=local. Không khởi tạo khi sử dụng AWS
 * Cognito.
 */
@Service
@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = false)
public class RefreshTokenService {

	private final RefreshTokenRepository refreshTokenRepository;

	private final KhachHangRepository khachHangRepository;

	private final NhanVienRepository nhanVienRepository;

	// Thời hạn Refresh Token tính bằng milliseconds
	private final long refreshExpiration;

	// Bộ sinh số ngẫu nhiên bảo mật
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	/**
	 * Constructor Injection.
	 */
	public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, KhachHangRepository khachHangRepository,
			NhanVienRepository nhanVienRepository, @Value("${jwt.refresh-expiration}") long refreshExpiration) {

		this.refreshTokenRepository = refreshTokenRepository;
		this.khachHangRepository = khachHangRepository;
		this.nhanVienRepository = nhanVienRepository;
		this.refreshExpiration = refreshExpiration;

		if (refreshExpiration <= 0) {

			throw new IllegalStateException("Thời hạn Refresh Token phải lớn hơn 0");
		}
	}

	// ================= TẠO REFRESH TOKEN =================

	/**
	 * Sinh Refresh Token ngẫu nhiên gồm 64 byte.
	 */
	private String taoRefreshToken() {

		byte[] tokenBytes = new byte[64];

		SECURE_RANDOM.nextBytes(tokenBytes);

		return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
	}

	// ================= HASH REFRESH TOKEN =================

	/**
	 * Băm Refresh Token bằng SHA-256. Chỉ lưu giá trị hash vào database.
	 */
	private String hashRefreshToken(String token) {

		try {

			MessageDigest digest = MessageDigest.getInstance("SHA-256");

			byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));

			return HexFormat.of().formatHex(hashBytes);

		} catch (NoSuchAlgorithmException exception) {

			throw new IllegalStateException("Không hỗ trợ thuật toán SHA-256", exception);
		}
	}

	// ================= REFRESH TOKEN KHÁCH HÀNG =================

	/**
	 * Tạo và lưu Refresh Token cho khách hàng.
	 */
	@Transactional
	public String taoVaLuuRefreshToken(Integer maKH) {

		KhachHang khachHang = khachHangRepository.findById(maKH)
				.orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng"));

		String refreshTokenGoc = taoRefreshToken();

		String tokenHash = hashRefreshToken(refreshTokenGoc);

		RefreshToken refreshToken = new RefreshToken();

		refreshToken.setKhachHang(khachHang);
		refreshToken.setTokenHash(tokenHash);

		LocalDateTime thoiDiemHienTai = LocalDateTime.now();

		refreshToken.setNgayTao(thoiDiemHienTai);

		refreshToken.setNgayHetHan(thoiDiemHienTai.plusSeconds(refreshExpiration / 1000));

		refreshTokenRepository.save(refreshToken);

		return refreshTokenGoc;
	}

	// ================= REFRESH TOKEN NHÂN VIÊN =================

	/**
	 * Tạo và lưu Refresh Token cho nhân viên và Admin.
	 */
	@Transactional
	public String taoVaLuuRefreshTokenChoNhanVien(Integer maNhanVien) {

		NhanVien nhanVien = nhanVienRepository.findById(maNhanVien)
				.orElseThrow(() -> new IllegalArgumentException("Không tìm thấy nhân viên"));

		String refreshTokenGoc = taoRefreshToken();

		String tokenHash = hashRefreshToken(refreshTokenGoc);

		RefreshToken refreshToken = new RefreshToken();

		refreshToken.setNhanVien(nhanVien);
		refreshToken.setTokenHash(tokenHash);

		LocalDateTime thoiDiemHienTai = LocalDateTime.now();

		refreshToken.setNgayTao(thoiDiemHienTai);

		refreshToken.setNgayHetHan(thoiDiemHienTai.plusSeconds(refreshExpiration / 1000));

		refreshTokenRepository.save(refreshToken);

		return refreshTokenGoc;
	}

	// ================= KIỂM TRA REFRESH TOKEN =================

	/**
	 * Kiểm tra Refresh Token còn thời hạn và chưa bị thu hồi.
	 */
	@Transactional(readOnly = true)
	public RefreshToken kiemTraRefreshToken(String refreshTokenGoc) {

		if (refreshTokenGoc == null || refreshTokenGoc.isBlank()) {

			throw new InvalidCredentialsException("Refresh Token không được cung cấp.");
		}

		String tokenHash = hashRefreshToken(refreshTokenGoc);

		LocalDateTime thoiDiemHienTai = LocalDateTime.now();

		return refreshTokenRepository.findByTokenHashAndNgayThuHoiIsNullAndNgayHetHanAfter(tokenHash, thoiDiemHienTai)
				.orElseThrow(() -> new InvalidCredentialsException("Refresh Token không hợp lệ hoặc đã hết hạn."));
	}

	// ================= THU HỒI REFRESH TOKEN =================

	/**
	 * Thu hồi Refresh Token khi đăng xuất.
	 */
	@Transactional
	public void thuHoiRefreshToken(String refreshTokenGoc) {

		RefreshToken refreshToken = kiemTraRefreshToken(refreshTokenGoc);

		refreshToken.setNgayThuHoi(LocalDateTime.now());

		refreshTokenRepository.save(refreshToken);
	}

	// ================= XOAY VÒNG REFRESH TOKEN =================

	/**
	 * Thu hồi Refresh Token cũ và cấp token mới.
	 */
	@Transactional
	public String xoayVongRefreshToken(String refreshTokenGoc) {

		RefreshToken tokenCu = kiemTraRefreshToken(refreshTokenGoc);

		// Thu hồi token cũ
		tokenCu.setNgayThuHoi(LocalDateTime.now());

		refreshTokenRepository.save(tokenCu);

		// Cấp token mới cho khách hàng
		if (tokenCu.getKhachHang() != null) {

			Integer maKH = tokenCu.getKhachHang().getMaKH();

			return taoVaLuuRefreshToken(maKH);
		}

		// Cấp token mới cho nhân viên hoặc Admin
		if (tokenCu.getNhanVien() != null) {

			Integer maNhanVien = tokenCu.getNhanVien().getMaNhanVien();

			return taoVaLuuRefreshTokenChoNhanVien(maNhanVien);
		}

		throw new IllegalStateException("Refresh Token không có tài khoản sở hữu hợp lệ.");
	}
}