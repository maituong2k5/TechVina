package com.phoneshop.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.dto.DangKyKhachHangRequestDTO;
import com.phoneshop.dto.DangKyKhachHangResponseDTO;
import com.phoneshop.dto.DangNhapRequestDTO;
import com.phoneshop.dto.DangNhapResponseDTO;
import com.phoneshop.entity.KhachHang;
import com.phoneshop.entity.NhanVien;
import com.phoneshop.entity.RefreshToken;
import com.phoneshop.entity.VaiTro;
import com.phoneshop.exception.InvalidCredentialsException;
import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.NhanVienRepository;
import com.phoneshop.repository.VaiTroRepository;

/**
 * Service xử lý xác thực JWT nội bộ.
 *
 * Chỉ hoạt động khi app.auth.mode=local. Không khởi tạo khi sử dụng AWS
 * Cognito.
 */
@Service
@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = false)
public class AuthService {

	private final KhachHangRepository khachHangRepository;
	private final NhanVienRepository nhanVienRepository;
	private final VaiTroRepository vaiTroRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;

	/**
	 * Constructor Injection.
	 */
	public AuthService(KhachHangRepository khachHangRepository, NhanVienRepository nhanVienRepository,
			VaiTroRepository vaiTroRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
			RefreshTokenService refreshTokenService) {

		this.khachHangRepository = khachHangRepository;
		this.nhanVienRepository = nhanVienRepository;
		this.vaiTroRepository = vaiTroRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
	}

	// ================= KIỂM TRA ĐĂNG KÝ =================

	private void kiemTraThongTinDangKy(DangKyKhachHangRequestDTO request) {

		if (khachHangRepository.existsByEmail(request.getEmail())
				|| nhanVienRepository.existsByEmail(request.getEmail())) {

			throw new IllegalArgumentException("Email đã được sử dụng");
		}

		if (khachHangRepository.existsBySoDienThoai(request.getSoDienThoai())) {

			throw new IllegalArgumentException("Số điện thoại đã được sử dụng");
		}
	}

	// ================= LẤY VAI TRÒ =================

	private VaiTro layVaiTroKhachHang() {

		VaiTro vaiTro = vaiTroRepository.findByTenVaiTro("CUSTOMER");

		if (vaiTro == null) {

			throw new IllegalStateException("Không tìm thấy vai trò CUSTOMER trong hệ thống");
		}

		return vaiTro;
	}

	// ================= TẠO KHÁCH HÀNG =================

	private KhachHang taoKhachHang(DangKyKhachHangRequestDTO request, VaiTro vaiTro) {

		KhachHang khachHang = new KhachHang();

		khachHang.setHoTen(request.getHoTen());
		khachHang.setEmail(request.getEmail());
		khachHang.setSoDienThoai(request.getSoDienThoai());
		khachHang.setNgaySinh(request.getNgaySinh());
		khachHang.setGioiTinh(request.getGioiTinh());

		// Mã hóa mật khẩu trước khi lưu
		khachHang.setMatKhau(passwordEncoder.encode(request.getMatKhau()));

		khachHang.setVaiTro(vaiTro);
		khachHang.setTrangThai(true);

		return khachHang;
	}

	// ================= PHẢN HỒI ĐĂNG KÝ =================

	private DangKyKhachHangResponseDTO taoPhanHoiDangKy(KhachHang khachHang) {

		DangKyKhachHangResponseDTO response = new DangKyKhachHangResponseDTO();

		response.setMaKH(khachHang.getMaKH());
		response.setHoTen(khachHang.getHoTen());
		response.setEmail(khachHang.getEmail());
		response.setSoDienThoai(khachHang.getSoDienThoai());
		response.setNgaySinh(khachHang.getNgaySinh());
		response.setGioiTinh(khachHang.getGioiTinh());
		response.setVaiTro(khachHang.getVaiTro().getTenVaiTro());

		return response;
	}

	// ================= ĐĂNG KÝ KHÁCH HÀNG =================

	@Transactional
	public DangKyKhachHangResponseDTO dangKyKhachHang(DangKyKhachHangRequestDTO request) {

		kiemTraThongTinDangKy(request);

		VaiTro vaiTro = layVaiTroKhachHang();

		KhachHang khachHang = taoKhachHang(request, vaiTro);

		KhachHang khachHangDaLuu = khachHangRepository.save(khachHang);

		return taoPhanHoiDangKy(khachHangDaLuu);
	}

	// ================= ĐĂNG NHẬP KHÁCH HÀNG =================

	private DangNhapResponseDTO taoPhanHoiDangNhap(KhachHang khachHang) {

		DangNhapResponseDTO response = new DangNhapResponseDTO();

		response.setMaTaiKhoan(khachHang.getMaKH());
		response.setHoTen(khachHang.getHoTen());
		response.setEmail(khachHang.getEmail());

		String vaiTro = khachHang.getVaiTro().getTenVaiTro();

		response.setVaiTro(vaiTro);

		String accessToken = jwtService.taoAccessToken(khachHang.getMaKH(), khachHang.getEmail(), vaiTro);

		response.setAccessToken(accessToken);

		String refreshToken = refreshTokenService.taoVaLuuRefreshToken(khachHang.getMaKH());

		response.setRefreshToken(refreshToken);

		return response;
	}

	// ================= ĐĂNG NHẬP NHÂN VIÊN =================

	private DangNhapResponseDTO taoPhanHoiDangNhap(NhanVien nhanVien) {

		DangNhapResponseDTO response = new DangNhapResponseDTO();

		response.setMaTaiKhoan(nhanVien.getMaNhanVien());
		response.setHoTen(nhanVien.getHoTen());
		response.setEmail(nhanVien.getEmail());

		String vaiTro = nhanVien.getVaiTro().getTenVaiTro();

		response.setVaiTro(vaiTro);

		String accessToken = jwtService.taoAccessToken(nhanVien.getMaNhanVien(), nhanVien.getEmail(), vaiTro);

		response.setAccessToken(accessToken);

		String refreshToken = refreshTokenService.taoVaLuuRefreshTokenChoNhanVien(nhanVien.getMaNhanVien());

		response.setRefreshToken(refreshToken);

		return response;
	}

	// ================= KIỂM TRA MẬT KHẨU =================

	private boolean kiemTraMatKhau(String matKhauNhap, String matKhauDaMaHoa) {

		// Tài khoản Cognito có thể không có mật khẩu nội bộ
		if (matKhauNhap == null || matKhauNhap.isBlank() || matKhauDaMaHoa == null || matKhauDaMaHoa.isBlank()) {

			return false;
		}

		return passwordEncoder.matches(matKhauNhap, matKhauDaMaHoa);
	}

	// ================= TÌM NHÂN VIÊN =================

	private NhanVien timNhanVienDangHoatDong(String email) {

		NhanVien nhanVien = nhanVienRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("Email hoặc mật khẩu không chính xác"));

		if (!Boolean.TRUE.equals(nhanVien.getTrangThai())) {

			throw new InvalidCredentialsException("Email hoặc mật khẩu không chính xác");
		}

		return nhanVien;
	}

	// ================= XỬ LÝ ĐĂNG NHẬP =================

	@Transactional
	public DangNhapResponseDTO dangNhap(DangNhapRequestDTO request) {

		String email = request.getEmail();
		String matKhau = request.getMatKhau();

		var khachHangOptional = khachHangRepository.findByEmail(email);

		// Kiểm tra tài khoản khách hàng
		if (khachHangOptional.isPresent()) {

			KhachHang khachHang = khachHangOptional.get();

			if (!Boolean.TRUE.equals(khachHang.getTrangThai()) || !kiemTraMatKhau(matKhau, khachHang.getMatKhau())) {

				throw new InvalidCredentialsException("Email hoặc mật khẩu không chính xác");
			}

			return taoPhanHoiDangNhap(khachHang);
		}

		// Kiểm tra tài khoản nhân viên hoặc Admin
		NhanVien nhanVien = timNhanVienDangHoatDong(email);

		if (!kiemTraMatKhau(matKhau, nhanVien.getMatKhau())) {

			throw new InvalidCredentialsException("Email hoặc mật khẩu không chính xác");
		}

		return taoPhanHoiDangNhap(nhanVien);
	}

	// ================= TẠO ACCESS TOKEN MỚI =================

	private String taoAccessTokenMoi(KhachHang khachHang) {

		return jwtService.taoAccessToken(khachHang.getMaKH(), khachHang.getEmail(),
				khachHang.getVaiTro().getTenVaiTro());
	}

	private String taoAccessTokenMoi(NhanVien nhanVien) {

		return jwtService.taoAccessToken(nhanVien.getMaNhanVien(), nhanVien.getEmail(),
				nhanVien.getVaiTro().getTenVaiTro());
	}

	// ================= KIỂM TRA REFRESH TOKEN =================

	private RefreshToken timRefreshTokenHopLe(String refreshTokenGoc) {

		RefreshToken refreshToken = refreshTokenService.kiemTraRefreshToken(refreshTokenGoc);

		if (refreshToken.getKhachHang() != null) {

			KhachHang khachHang = refreshToken.getKhachHang();

			if (!Boolean.TRUE.equals(khachHang.getTrangThai())) {

				throw new InvalidCredentialsException("Tài khoản đã bị vô hiệu hóa.");
			}

			return refreshToken;
		}

		if (refreshToken.getNhanVien() != null) {

			NhanVien nhanVien = refreshToken.getNhanVien();

			if (!Boolean.TRUE.equals(nhanVien.getTrangThai())) {

				throw new InvalidCredentialsException("Tài khoản đã bị vô hiệu hóa.");
			}

			return refreshToken;
		}

		throw new InvalidCredentialsException("Refresh Token không hợp lệ.");
	}

	// ================= LÀM MỚI TOKEN =================

	@Transactional
	public DangNhapResponseDTO lamMoiToken(String refreshTokenGoc) {

		RefreshToken refreshToken = timRefreshTokenHopLe(refreshTokenGoc);

		DangNhapResponseDTO response = new DangNhapResponseDTO();

		if (refreshToken.getKhachHang() != null) {

			KhachHang khachHang = refreshToken.getKhachHang();

			response.setMaTaiKhoan(khachHang.getMaKH());
			response.setHoTen(khachHang.getHoTen());
			response.setEmail(khachHang.getEmail());

			response.setVaiTro(khachHang.getVaiTro().getTenVaiTro());

			response.setAccessToken(taoAccessTokenMoi(khachHang));

		} else if (refreshToken.getNhanVien() != null) {

			NhanVien nhanVien = refreshToken.getNhanVien();

			response.setMaTaiKhoan(nhanVien.getMaNhanVien());
			response.setHoTen(nhanVien.getHoTen());
			response.setEmail(nhanVien.getEmail());

			response.setVaiTro(nhanVien.getVaiTro().getTenVaiTro());

			response.setAccessToken(taoAccessTokenMoi(nhanVien));
		}

		// Xoay vòng Refresh Token
		String refreshTokenMoi = refreshTokenService.xoayVongRefreshToken(refreshTokenGoc);

		response.setRefreshToken(refreshTokenMoi);

		return response;
	}

	// ================= ĐĂNG XUẤT =================

	@Transactional
	public void dangXuat(String refreshTokenGoc) {

		if (refreshTokenGoc == null || refreshTokenGoc.isBlank()) {

			throw new InvalidCredentialsException("Không tìm thấy Refresh Token.");
		}

		refreshTokenService.thuHoiRefreshToken(refreshTokenGoc);
	}
}