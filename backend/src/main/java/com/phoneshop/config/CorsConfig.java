package com.phoneshop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cấu hình CORS cho hệ thống TechVina.
 *
 * Hỗ trợ ba môi trường: - dev: Phát triển với AWS Cognito. - local: Kiểm thử
 * JWT nội bộ. - prod: Triển khai AWS EC2.
 */
@Configuration
public class CorsConfig {

	// Địa chỉ Frontend ReactJS Local
	private static final String LOCAL_FRONTEND = "http://localhost:5173";

	// Địa chỉ Frontend AWS CloudFront
	private static final String CLOUDFRONT_FRONTEND = "https://d3eaxah39tohf.cloudfront.net";

	private final Environment environment;

	/**
	 * Constructor Injection.
	 */
	public CorsConfig(Environment environment) {

		this.environment = environment;
	}

	// ================= XÁC ĐỊNH ORIGIN =================

	/**
	 * Xác định danh sách Origin được phép theo môi trường đang hoạt động.
	 */
	private String[] layDanhSachOrigin() {

		// Production luôn được ưu tiên
		if (environment.matchesProfiles("prod")) {

			return new String[] { CLOUDFRONT_FRONTEND };
		}

		// Local chỉ cho phép ReactJS Local
		if (environment.matchesProfiles("local")) {

			return new String[] { LOCAL_FRONTEND };
		}

		// Development hỗ trợ ReactJS Local và CloudFront
		if (environment.matchesProfiles("dev")) {

			return new String[] { LOCAL_FRONTEND, CLOUDFRONT_FRONTEND };
		}

		// Không cho phép Origin khi profile không hợp lệ
		throw new IllegalStateException("Không tìm thấy Spring Profile hợp lệ cho CORS");
	}

	// ================= CẤU HÌNH CORS =================

	/**
	 * Cấu hình CORS cho REST API.
	 */
	@Bean
	public WebMvcConfigurer corsConfigurer() {

		String[] allowedOrigins = layDanhSachOrigin();

		return new WebMvcConfigurer() {

			@Override
			public void addCorsMappings(CorsRegistry registry) {

				registry.addMapping("/api/**")

						// Origin theo môi trường
						.allowedOrigins(allowedOrigins)

						// Các phương thức HTTP được phép
						.allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")

						// Các Header được phép gửi
						.allowedHeaders("Authorization", "Content-Type", "Accept", "X-Requested-With", "Cache-Control",
								"Pragma")

						// Các Header Frontend được phép đọc
						.exposedHeaders("Location", "WWW-Authenticate")

						// Hỗ trợ Cookie và Credentials
						.allowCredentials(true)

						// Cache preflight trong 1 giờ
						.maxAge(3600);
			}
		};
	}
}