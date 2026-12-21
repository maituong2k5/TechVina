package com.phoneshop.config;

import org.springframework.beans.factory.annotation.Value;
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

@Configuration
public class SecurityConfig {

	// Filter xác thực JWT Local.
	private final JwtAuthenticationFilter jwtAuthenticationFilter;

	// Xử lý lỗi khi người dùng chưa được xác thực.
	private final RestAuthenticationEntryPoint authenticationEntryPoint;

	// Đọc chế độ xác thực từ file properties.
	@Value("${app.auth.mode:cognito}")
	private String authMode;

	// Constructor Injection.
	public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
			RestAuthenticationEntryPoint authenticationEntryPoint) {

		this.jwtAuthenticationFilter = jwtAuthenticationFilter;
		this.authenticationEntryPoint = authenticationEntryPoint;
	}

	/**
	 * Cấu hình bảo mật cho các REST API.
	 */
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http,
			JwtAuthenticationConverter cognitoJwtAuthenticationConverter) throws Exception {

		http
				// Tắt CSRF.
				.csrf(AbstractHttpConfigurer::disable)

				// Kích hoạt CORS.
				.cors(Customizer.withDefaults())

				// Xử lý lỗi chưa xác thực.
				.exceptionHandling(exception -> exception.authenticationEntryPoint(authenticationEntryPoint))

				// Không sử dụng HTTP Session.
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

				// Cấu hình quyền truy cập API.
				.authorizeHttpRequests(auth -> {

					if ("local".equalsIgnoreCase(authMode)) {
						auth.requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/refresh",
								"/api/auth/logout").permitAll();
					} else {
						auth.requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/refresh",
								"/api/auth/logout").denyAll();
					}
					auth

							.dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()

							// Kiểm tra sức khỏe Backend.
							.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()

							// API xem sản phẩm nổi bật công khai.
							.requestMatchers(HttpMethod.GET, "/api/san-pham", "/api/san-pham/noi-bat", "/api/san-pham/ban-chay", "/api/san-pham/moi", "/api/san-pham/flash-sale").permitAll()

							// API xem thông tin sản phẩm.
							.requestMatchers(HttpMethod.GET, "/api/san-pham/*/chi-tiet", "/api/san-pham/*/phien-ban",
									"/api/phien-ban/*/anh", "/api/danh-muc/active", "/api/hang/active", "/api/danh-gia/*/thong-ke", "/api/thong-so-ky-thuat/**")
							.permitAll()

							// API dành riêng cho quản trị viên.
							.requestMatchers("/api/admin/**").hasRole(RoleConfig.ADMIN)

							// API dành cho nhân viên và quản trị viên.
							.requestMatchers("/api/nhan-vien/**").hasAnyRole(RoleConfig.STAFF, RoleConfig.ADMIN)

							// API dành cho khách hàng và quản trị viên.
							.requestMatchers("/api/khach-hang/**").hasAnyRole(RoleConfig.CUSTOMER, RoleConfig.ADMIN)

							// API đặt hàng dành riêng cho khách hàng.
							.requestMatchers("/api/don-hang", "/api/don-hang/**").hasRole(RoleConfig.CUSTOMER)

							// Các API còn lại yêu cầu xác thực.
							.anyRequest().authenticated();
				});

		// Xác thực JWT Local.
		if ("local".equalsIgnoreCase(authMode)) {

			http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

		}

		// Xác thực JWT do AWS Cognito cấp.
		else if ("cognito".equalsIgnoreCase(authMode)) {

			http.oauth2ResourceServer(
					oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(cognitoJwtAuthenticationConverter)));

		}

		// Ngăn ứng dụng khởi động nếu cấu hình không hợp lệ.
		else {
			throw new IllegalStateException("Chế độ xác thực không hợp lệ: " + authMode);
		}

		return http.build();
	}

	/**
	 * Ngăn Spring Boot tự động đăng ký JWT Filter vào Servlet Container.
	 */
	@Bean
	public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(
			JwtAuthenticationFilter jwtAuthenticationFilter) {

		FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(
				jwtAuthenticationFilter);

		registration.setEnabled(false);

		return registration;
	}
}