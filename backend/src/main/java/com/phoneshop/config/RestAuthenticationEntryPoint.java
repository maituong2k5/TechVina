package com.phoneshop.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Xử lý trường hợp người dùng chưa xác thực hoặc Access Token không hợp lệ.
 *
 * Trả về HTTP 401 với định dạng JSON thống nhất.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final ObjectMapper objectMapper;

	/**
	 * Constructor Injection.
	 */
	public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {

		this.objectMapper = objectMapper;
	}

	/**
	 * Xử lý lỗi xác thực.
	 */
	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException, ServletException {

		// Không ghi thêm nếu response đã được gửi
		if (response.isCommitted()) {
			return;
		}

		// Thiết lập HTTP Status 401
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

		// Thiết lập định dạng JSON
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);

		// Hỗ trợ tiếng Việt
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());

		// Header xác thực Bearer Token
		response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

		// Không lưu cache phản hồi lỗi xác thực
		response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");

		// Kiểm tra người dùng đã gửi token hay chưa
		String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

		String message;

		if (authorizationHeader == null || authorizationHeader.isBlank()) {

			message = "Bạn cần đăng nhập để truy cập tài nguyên này.";

		} else {

			message = "Phiên đăng nhập không hợp lệ hoặc đã hết hạn. " + "Vui lòng đăng nhập lại.";
		}

		// Tạo cấu trúc JSON phản hồi
		Map<String, Object> error = new LinkedHashMap<>();

		error.put("timestamp", OffsetDateTime.now().toString());

		error.put("status", HttpStatus.UNAUTHORIZED.value());

		error.put("error", HttpStatus.UNAUTHORIZED.getReasonPhrase());

		error.put("message", message);

		error.put("path", request.getRequestURI());

		// Chuyển Map thành JSON và trả về Frontend
		objectMapper.writeValue(response.getOutputStream(), error);
	}
}