package com.phoneshop.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import com.phoneshop.service.KhachHangAccessService;
import com.phoneshop.service.NhanVienAccessService;

/**
 * Cấu hình chuyển đổi nhóm Cognito thành quyền Spring Security.
 *
 * Đồng thời kiểm tra trạng thái tài khoản trong MySQL.
 */
@Configuration
public class CognitoRoleConfig {

	private final NhanVienAccessService nhanVienAccessService;

	private final KhachHangAccessService khachHangAccessService;

	// Constructor injection.
	public CognitoRoleConfig(NhanVienAccessService nhanVienAccessService,
			KhachHangAccessService khachHangAccessService) {

		this.nhanVienAccessService = nhanVienAccessService;
		this.khachHangAccessService = khachHangAccessService;
	}

	@Bean
	public JwtAuthenticationConverter cognitoJwtAuthenticationConverter() {

		// Giữ lại các quyền OAuth2 mặc định.
		JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

		converter.setJwtGrantedAuthoritiesConverter(jwt -> {

			Collection<GrantedAuthority> authorities = new ArrayList<>(scopeConverter.convert(jwt));

			// Lấy định danh người dùng từ JWT đã xác thực.
			String cognitoSub = jwt.getSubject();

			if (cognitoSub == null || cognitoSub.isBlank()) {

				throw loiTaiKhoan("Định danh tài khoản không hợp lệ");
			}

			// Lấy danh sách nhóm từ Cognito.
			List<String> groups = jwt.getClaimAsStringList("cognito:groups");

			if (groups == null || groups.isEmpty()) {

				throw loiTaiKhoan("Tài khoản chưa được cấp vai trò hợp lệ");
			}

			boolean laAdmin = groups.contains("ADMIN");

			boolean laStaff = groups.contains("STAFF");

			boolean laCustomer = groups.contains("CUSTOMER");

			// ==================== ADMIN / STAFF ====================

			if (laAdmin || laStaff) {

				// Kiểm tra vai trò và trạng thái trong MySQL.
				String vaiTro = nhanVienAccessService.layVaiTroNhanVienDangHoatDong(cognitoSub)
						.orElseThrow(() -> loiTaiKhoan("Tài khoản nhân viên không hợp lệ " + "hoặc đã bị khóa"));

				// Vai trò MySQL phải phù hợp với nhóm Cognito.
				if (!groups.contains(vaiTro)) {

					throw loiTaiKhoan("Vai trò tài khoản không hợp lệ");
				}

				if (!"ADMIN".equals(vaiTro) && !"STAFF".equals(vaiTro)) {

					throw loiTaiKhoan("Vai trò nhân viên không hợp lệ");
				}

				// Chỉ cấp quyền theo vai trò đã xác minh.
				authorities.add(new SimpleGrantedAuthority("ROLE_" + vaiTro));

				return authorities;
			}

			// ==================== CUSTOMER ====================

			if (laCustomer) {

				// Kiểm tra trạng thái tài khoản khách hàng.
				if (!khachHangAccessService.choPhepXacThuc(cognitoSub)) {

					throw loiTaiKhoan("Tài khoản khách hàng không hợp lệ " + "hoặc đã bị khóa");
				}

				authorities.add(new SimpleGrantedAuthority("ROLE_CUSTOMER"));

				return authorities;
			}

			// Không chấp nhận nhóm ngoài hệ thống TechVina.
			throw loiTaiKhoan("Tài khoản chưa được cấp vai trò hợp lệ");
		});

		return converter;
	}

	// ==================== XỬ LÝ LỖI XÁC THỰC ====================

	private OAuth2AuthenticationException loiTaiKhoan(String message) {

		return new OAuth2AuthenticationException(new OAuth2Error("invalid_token", message, null));
	}
}