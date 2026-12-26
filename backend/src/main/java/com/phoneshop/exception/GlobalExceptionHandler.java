package com.phoneshop.exception;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Xử lý tập trung ngoại lệ REST API của TechVina.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String LOI_HE_THONG =
            "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.";

    // ================= PHẢN HỒI LỖI =================

    private Map<String, Object> taoDuLieuLoi(
            HttpStatusCode status,
            String message,
            HttpServletRequest request) {

        Map<String, Object> error = new LinkedHashMap<>();

        HttpStatus httpStatus = HttpStatus.resolve(status.value());

        error.put("timestamp", OffsetDateTime.now().toString());
        error.put("status", status.value());
        error.put("error", httpStatus != null
                ? httpStatus.getReasonPhrase()
                : "HTTP Error");
        error.put("message", message);
        error.put("path", request.getRequestURI());

        return error;
    }

    private ResponseEntity<Map<String, Object>> taoPhanHoiLoi(
            HttpStatusCode status,
            String message,
            HttpServletRequest request) {

        return ResponseEntity.status(status)
                .body(taoDuLieuLoi(status, message, request));
    }

    // ================= VALIDATION - 400 =================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()));

        Map<String, Object> response = taoDuLieuLoi(
                HttpStatus.BAD_REQUEST,
                "Dữ liệu đầu vào không hợp lệ.",
                request);

        response.put("errors", errors);

        return ResponseEntity.badRequest().body(response);
    }

    // ================= ĐĂNG NHẬP - 401 =================

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiDangNhap(
            InvalidCredentialsException exception,
            HttpServletRequest request) {

        return taoPhanHoiLoi(
                HttpStatus.UNAUTHORIZED,
                exception.getMessage(),
                request);
    }

    // ================= DỮ LIỆU KHÔNG HỢP LỆ =================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> xuLyDuLieuKhongHopLe(
            IllegalArgumentException exception,
            HttpServletRequest request) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = "Dữ liệu đầu vào không hợp lệ.";
        }

        return taoPhanHoiLoi(
                HttpStatus.BAD_REQUEST,
                message,
                request);
    }

    // ================= RESPONSE STATUS EXCEPTION =================

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiTrangThaiHTTP(
            ResponseStatusException exception,
            HttpServletRequest request) {

        HttpStatusCode status = exception.getStatusCode();

        String message = exception.getReason();

        if (status.is5xxServerError()) {

            logger.error("Lỗi hệ thống tại API {}",
                    request.getRequestURI(), exception);

            message = LOI_HE_THONG;

        } else if (message == null || message.isBlank()) {

            message = "Không thể thực hiện yêu cầu.";
        }

        return ResponseEntity.status(status)
                .headers(exception.getHeaders())
                .body(taoDuLieuLoi(status, message, request));
    }

    // ================= SAI KIỂU DỮ LIỆU - 400 =================

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> xuLySaiKieuDuLieu(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request) {

        return taoPhanHoiLoi(
                HttpStatus.BAD_REQUEST,
                "Tham số " + exception.getName() + " không hợp lệ.",
                request);
    }

    // ================= THIẾU THAM SỐ - 400 =================

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> xuLyThieuThamSo(
            MissingServletRequestParameterException exception,
            HttpServletRequest request) {

        return taoPhanHoiLoi(
                HttpStatus.BAD_REQUEST,
                "Thiếu tham số bắt buộc: "
                        + exception.getParameterName(),
                request);
    }

    // ================= JSON KHÔNG HỢP LỆ - 400 =================

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiJSON(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        return taoPhanHoiLoi(
                HttpStatus.BAD_REQUEST,
                "Dữ liệu JSON không hợp lệ hoặc bị thiếu.",
                request);
    }

    // ================= RÀNG BUỘC DATABASE - 409 =================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiRangBuocDuLieu(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {

        Throwable cause = exception.getMostSpecificCause();
        if (cause instanceof SQLException sqlException) {
            logger.warn(
                    "Vi phạm ràng buộc dữ liệu tại API {} (sqlState={}, vendorCode={})",
                    request.getRequestURI(),
                    sqlException.getSQLState(),
                    sqlException.getErrorCode());
        } else {
            logger.warn(
                    "Vi phạm ràng buộc dữ liệu tại API {} (cause={})",
                    request.getRequestURI(),
                    cause.getClass().getSimpleName());
        }

        return taoPhanHoiLoi(
                HttpStatus.CONFLICT,
                "Dữ liệu bị trùng lặp hoặc vi phạm ràng buộc dữ liệu.",
                request);
    }

    // ================= KHÓA DỮ LIỆU - 409 =================

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiKhoaDuLieu(
            PessimisticLockingFailureException exception,
            HttpServletRequest request) {

        return taoPhanHoiLoi(
                HttpStatus.CONFLICT,
                "Dữ liệu đang được xử lý. Vui lòng thử lại sau.",
                request);
    }

    // ================= KHÔNG CÓ QUYỀN - 403 =================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> xuLyKhongCoQuyen(
            AccessDeniedException exception,
            HttpServletRequest request) {

        return taoPhanHoiLoi(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền truy cập tài nguyên này.",
                request);
    }

    // ================= LỖI HỆ THỐNG =================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiHeThong(
            Exception exception,
            HttpServletRequest request) {

        if (exception instanceof ErrorResponse errorResponse) {

            HttpStatusCode status = errorResponse.getStatusCode();

            String message = switch (status.value()) {

                case 400 -> "Yêu cầu không hợp lệ.";

                case 404 -> "Không tìm thấy tài nguyên yêu cầu.";

                case 405 -> "Phương thức HTTP không được hỗ trợ.";

                case 406 -> "Định dạng phản hồi không được hỗ trợ.";

                case 415 -> "Định dạng dữ liệu gửi lên không được hỗ trợ.";

                default -> status.is5xxServerError()
                        ? LOI_HE_THONG
                        : "Không thể thực hiện yêu cầu.";
            };

            if (status.is5xxServerError()) {

                logger.error("Lỗi Spring MVC tại API {}",
                        request.getRequestURI(), exception);
            }

            return ResponseEntity.status(status)
                    .headers(errorResponse.getHeaders())
                    .body(taoDuLieuLoi(status, message, request));
        }

        logger.error("Lỗi hệ thống tại API {}",
                request.getRequestURI(), exception);

        return taoPhanHoiLoi(
                HttpStatus.INTERNAL_SERVER_ERROR,
                LOI_HE_THONG,
                request);
    }
}