package com.phoneshop.config;

import java.io.IOException;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.phoneshop.service.JwtService;
import com.phoneshop.service.LocalAccountAccessService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Filter xác thực JWT nội bộ của TechVina.
 *
 * Chỉ hoạt động khi app.auth.mode=local. Không khởi tạo khi sử dụng AWS
 * Cognito.
 */
@Component
@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = false)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final JwtService jwtService;

	private final LocalAccountAccessService accountAccess;

	/**
	 * Constructor Injection.
	 */
	public JwtAuthenticationFilter(JwtService jwtService, LocalAccountAccessService accountAccess) {

		this.jwtService = jwtService;
		this.accountAccess = accountAccess;
	}

	// ================= TRÍCH XUẤT TOKEN =================

	/**
	 * Lấy JWT từ Authorization Header.
	 */
	private String trichXuatToken(HttpServletRequest request) {

		String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

		if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {

			return null;
		}

		String token = authorizationHeader.substring(7).trim();

		if (token.isBlank()) {
			return null;
		}

		return token;
	}

	// ================= XỬ LÝ XÁC THỰC =================

	/**
	 * Kiểm tra JWT và thiết lập thông tin xác thực cho Spring Security.
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		// Lấy token từ request
		String token = trichXuatToken(request);

		// Không có token thì tiếp tục chuỗi Filter
		if (token == null) {

			filterChain.doFilter(request, response);
			return;
		}

		// Kiểm tra tính hợp lệ của JWT
		if (!jwtService.kiemTraTokenHopLe(token)) {

			filterChain.doFilter(request, response);
			return;
		}

		// Lấy thông tin tài khoản từ JWT
		Integer maTaiKhoan = jwtService.trichXuatMaTaiKhoan(token);

		String email = jwtService.trichXuatEmail(token);

		String vaiTro = jwtService.trichXuatVaiTro(token);

		// Kiểm tra thông tin tài khoản trong database
		// Bao gồm trạng thái hoạt động và vai trò
		if (!accountAccess.choPhepXacThuc(maTaiKhoan, email, vaiTro)) {

			filterChain.doFilter(request, response);
			return;
		}

		// Chỉ thiết lập xác thực khi chưa có
		// thông tin đăng nhập trong SecurityContext
		if (SecurityContextHolder.getContext().getAuthentication() == null) {

			// Chuyển vai trò thành quyền của Spring Security
			List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + vaiTro));

			// Tạo đối tượng xác thực
			UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(email, null,
					authorities);

			// Lưu thông tin xác thực vào SecurityContext
			SecurityContextHolder.getContext().setAuthentication(authentication);
		}

		// Tiếp tục xử lý request
		filterChain.doFilter(request, response);
	}
}