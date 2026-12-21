package com.phoneshop.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Xử lý trường hợp người dùng đã đăng nhập nhưng không có quyền truy cập tài
 * nguyên.
 *
 * Trả về HTTP 403 với định dạng JSON thống nhất.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

	private final ObjectMapper objectMapper;

	// Xử lý header xác thực Bearer Token
	private final BearerTokenAccessDeniedHandler bearerHandler = new BearerTokenAccessDeniedHandler();

	/**
	 * Constructor Injection.
	 */
	public RestAccessDeniedHandler(ObjectMapper objectMapper) {

		this.objectMapper = objectMapper;
	}

	/**
	 * Xử lý lỗi không đủ quyền truy cập.
	 */
	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException, ServletException {

		// Không ghi thêm nếu response đã được gửi
		if (response.isCommitted()) {
			return;
		}

		// Giữ cơ chế xử lý header Bearer của Spring Security
		bearerHandler.handle(request, response, accessDeniedException);

		if (response.isCommitted()) {
			return;
		}

		// Thiết lập HTTP 403 Forbidden
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);

		// Thiết lập định dạng JSON
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);

		// Hỗ trợ tiếng Việt
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());

		// Không lưu cache phản hồi lỗi
		response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");

		// Tạo dữ liệu phản hồi
		Map<String, Object> error = new LinkedHashMap<>();

		error.put("timestamp", OffsetDateTime.now().toString());

		error.put("status", HttpStatus.FORBIDDEN.value());

		error.put("error", HttpStatus.FORBIDDEN.getReasonPhrase());

		error.put("message", "Bạn không có quyền truy cập tài nguyên này.");

		error.put("path", request.getRequestURI());

		// Chuyển dữ liệu thành JSON và trả về Frontend
		objectMapper.writeValue(response.getOutputStream(), error);
	}
}