package com.phoneshop.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.DispatcherType;

/**
 * Cấu hình bảo mật hệ thống TechVina.
 *
 * Hỗ trợ hai chế độ xác thực: - local: JWT nội bộ. - cognito: AWS Cognito.
 *
 * Chuẩn hóa phản hồi lỗi 401 và 403.
 */
@Configuration
public class SecurityConfig {

	// Chỉ lấy JWT Filter khi sử dụng Local
	private final ObjectProvider<JwtAuthenticationFilter> jwtAuthenticationFilterProvider;

	// Xử lý lỗi 401 Unauthorized
	private final RestAuthenticationEntryPoint authenticationEntryPoint;

	// Xử lý lỗi 403 Forbidden
	private final RestAccessDeniedHandler accessDeniedHandler;

	// Mặc định sử dụng AWS Cognito
	@Value("${app.auth.mode:cognito}")
	private String authMode;

	/**
	 * Constructor Injection.
	 */
	public SecurityConfig(ObjectProvider<JwtAuthenticationFilter> jwtAuthenticationFilterProvider,
			RestAuthenticationEntryPoint authenticationEntryPoint, RestAccessDeniedHandler accessDeniedHandler) {

		this.jwtAuthenticationFilterProvider = jwtAuthenticationFilterProvider;

		this.authenticationEntryPoint = authenticationEntryPoint;

		this.accessDeniedHandler = accessDeniedHandler;
	}

	// ================= SECURITY FILTER CHAIN =================

	/**
	 * Cấu hình xác thực và phân quyền API.
	 */
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http,
			ObjectProvider<JwtAuthenticationConverter> cognitoConverterProvider) throws Exception {

		boolean localMode = "local".equalsIgnoreCase(authMode);

		boolean cognitoMode = "cognito".equalsIgnoreCase(authMode);

		// Kiểm tra chế độ xác thực
		if (!localMode && !cognitoMode) {

			throw new IllegalStateException("Chế độ xác thực không hợp lệ: " + authMode);
		}

		// ================= CẤU HÌNH CHUNG =================

		http
				// Giữ nguyên cấu hình CSRF hiện tại
				.csrf(AbstractHttpConfigurer::disable)

				// Sử dụng cấu hình CORS của hệ thống
				.cors(Customizer.withDefaults())

				// Tắt form đăng nhập mặc định
				.formLogin(AbstractHttpConfigurer::disable)

				// Tắt HTTP Basic
				.httpBasic(AbstractHttpConfigurer::disable)

				// Tắt logout mặc định của Spring Security
				.logout(AbstractHttpConfigurer::disable)

				// Không lưu phiên đăng nhập trên server
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

				// Chuẩn hóa phản hồi lỗi xác thực và phân quyền
				.exceptionHandling(exception -> exception

						// HTTP 401
						.authenticationEntryPoint(authenticationEntryPoint)

						// HTTP 403
						.accessDeniedHandler(accessDeniedHandler));

		// ================= PHÂN QUYỀN API =================

		http.authorizeHttpRequests(auth -> {

			// Cho phép Spring xử lý lỗi nội bộ
			auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();

			// ================= HEALTH CHECK =================

			auth.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll();

			// ================= XÁC THỰC LOCAL =================

			if (localMode) {

				// Chỉ cho phép API đăng nhập nội bộ
				// khi sử dụng chế độ Local
				auth.requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/refresh",
						"/api/auth/logout").permitAll();
			}

			// Chặn các API xác thực nội bộ còn lại
			auth.requestMatchers("/api/auth", "/api/auth/**").denyAll();

			// ================= API CÔNG KHAI =================

			// Khách chưa đăng nhập có thể xem sản phẩm
			auth.requestMatchers(HttpMethod.GET, "/api/san-pham/noi-bat", "/api/san-pham/*/chi-tiet",
					"/api/san-pham/*/phien-ban", "/api/phien-ban/*/anh", "/api/danh-muc/active",
					"/api/thong-so-ky-thuat/*").permitAll();

			// ================= LIÊN KẾT COGNITO =================

			if (cognitoMode) {

				// Kiểm tra tài khoản đang đăng nhập
				auth.requestMatchers(HttpMethod.GET, "/api/account-link/me").authenticated();

				// Liên kết tài khoản khách hàng với MySQL
				auth.requestMatchers(HttpMethod.POST, "/api/account-link/customer").hasRole(RoleConfig.CUSTOMER);
			}

			// Chặn các API liên kết chưa được khai báo
			auth.requestMatchers("/api/account-link/**").denyAll();

			// ================= DANH MỤC =================

			// Chỉ Admin được xem toàn bộ danh mục
			// bao gồm danh mục đang bị ẩn
			auth.requestMatchers(HttpMethod.GET, "/api/danh-muc", "/api/danh-muc/*").hasRole(RoleConfig.ADMIN);

			// Chặn các thao tác ghi dữ liệu
			// trên API danh mục cũ
			auth.requestMatchers("/api/danh-muc", "/api/danh-muc/**").denyAll();

			// ================= QUYỀN ADMIN =================

			// Quản lý nhân viên
			// Quản lý khách hàng
			// Quản lý danh mục
			auth.requestMatchers("/api/admin/**").hasRole(RoleConfig.ADMIN);

			// ================= QUYỀN ADMIN VÀ STAFF =================

			// Quản lý sản phẩm
			// Quản lý phiên bản
			// Quản lý giá bán
			// Quản lý tồn kho
			// Quản lý đơn hàng
			// Dashboard
			// Lookup
			auth.requestMatchers("/api/nhan-vien/**").hasAnyRole(RoleConfig.STAFF, RoleConfig.ADMIN);

			// ================= QUYỀN KHÁCH HÀNG =================

			// Thông tin khách hàng
			auth.requestMatchers("/api/khach-hang/**").hasAnyRole(RoleConfig.CUSTOMER, RoleConfig.ADMIN);

			// Đặt hàng và xem đơn hàng cá nhân
			auth.requestMatchers("/api/don-hang", "/api/don-hang/**").hasRole(RoleConfig.CUSTOMER);

			// ================= MẶC ĐỊNH =================

			// Chặn các API chưa được khai báo quyền
			auth.anyRequest().denyAll();
		});

		// ================= JWT LOCAL =================

		if (localMode) {

			// Lấy JWT Filter khi sử dụng Local
			JwtAuthenticationFilter jwtAuthenticationFilter = jwtAuthenticationFilterProvider.getObject();

			http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		}

		// ================= AWS COGNITO =================

		if (cognitoMode) {

			JwtAuthenticationConverter cognitoConverter = cognitoConverterProvider.getObject();

			http.oauth2ResourceServer(oauth2 -> oauth2

					// Chuẩn hóa lỗi 401 của Cognito
					.authenticationEntryPoint(authenticationEntryPoint)

					// Chuẩn hóa lỗi 403 của Cognito
					.accessDeniedHandler(accessDeniedHandler)

					// Chuyển đổi quyền từ JWT Cognito
					.jwt(jwt -> jwt.jwtAuthenticationConverter(cognitoConverter)));
		}

		return http.build();
	}

	// ================= ĐĂNG KÝ JWT FILTER =================

	/**
	 * Chỉ cấu hình JWT Filter khi sử dụng Local.
	 *
	 * Ngăn Spring Boot đăng ký Filter tự động bên ngoài SecurityFilterChain.
	 */
	@Bean
	@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = false)
	public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(
			JwtAuthenticationFilter jwtAuthenticationFilter) {

		FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(
				jwtAuthenticationFilter);

		registration.setEnabled(false);

		return registration;
	}
}