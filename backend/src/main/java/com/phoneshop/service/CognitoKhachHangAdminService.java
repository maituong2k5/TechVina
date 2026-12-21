package com.phoneshop.service;

import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminDisableUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminEnableUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminListGroupsForUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;

/**
 * Service quản lý trạng thái tài khoản CUSTOMER trên AWS Cognito.
 */
@Service
public class CognitoKhachHangAdminService {

	private static final Logger logger = LoggerFactory.getLogger(CognitoKhachHangAdminService.class);

	private final CognitoIdentityProviderClient cognitoClient;

	private final String userPoolId;

	// Constructor injection.
	public CognitoKhachHangAdminService(CognitoIdentityProviderClient cognitoClient,
			@Value("${cognito.user-pool-id}") String userPoolId) {

		this.cognitoClient = cognitoClient;
		this.userPoolId = userPoolId;
	}

	// ==================== CẬP NHẬT TRẠNG THÁI ====================

	/**
	 * Khóa hoặc mở khóa tài khoản khách hàng.
	 */
	public void capNhatTrangThaiKhachHang(String cognitoSub, String email, boolean trangThai) {

		if (cognitoSub == null || cognitoSub.isBlank()) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Khách hàng chưa liên kết với AWS Cognito");
		}

		try {

			// Tìm và xác minh đúng tài khoản.
			AdminGetUserResponse user = timTaiKhoanCognito(cognitoSub, email);

			kiemTraCognitoSub(user, cognitoSub);

			String username = user.username();

			if (username == null || username.isBlank()) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Không xác định được tài khoản Cognito");
			}

			// Chỉ cho phép thao tác trên tài khoản CUSTOMER.
			kiemTraNhomKhachHang(username);

			// true: Mở khóa tài khoản.
			if (trangThai) {

				cognitoClient.adminEnableUser(
						AdminEnableUserRequest.builder().userPoolId(userPoolId).username(username).build());

			} else {

				// false: Khóa tài khoản.
				cognitoClient.adminDisableUser(
						AdminDisableUserRequest.builder().userPoolId(userPoolId).username(username).build());
			}

		} catch (UserNotFoundException exception) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Không tìm thấy khách hàng trên AWS Cognito");

		} catch (SdkException exception) {

			throw xuLyLoiCognito(exception);
		}
	}

	// ==================== TÌM TÀI KHOẢN ====================

	/**
	 * Ưu tiên tìm bằng CognitoSub. Nếu không tìm thấy, thử tìm bằng email.
	 */
	private AdminGetUserResponse timTaiKhoanCognito(String cognitoSub, String email) {

		try {

			return layThongTinTaiKhoan(cognitoSub);

		} catch (UserNotFoundException exception) {

			if (email == null || email.isBlank()) {
				throw exception;
			}

			return layThongTinTaiKhoan(email.trim());
		}
	}

	private AdminGetUserResponse layThongTinTaiKhoan(String username) {

		return cognitoClient
				.adminGetUser(AdminGetUserRequest.builder().userPoolId(userPoolId).username(username).build());
	}

	// ==================== XÁC MINH TÀI KHOẢN ====================

	/**
	 * Kiểm tra sub trả về từ Cognito phải khớp với CognitoSub đang lưu trong MySQL.
	 */
	private void kiemTraCognitoSub(AdminGetUserResponse user, String cognitoSub) {

		String subThucTe = user.userAttributes().stream().filter(attribute -> "sub".equals(attribute.name()))
				.map(attribute -> attribute.value()).findFirst().orElse(null);

		if (!cognitoSub.equals(subThucTe)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Thông tin liên kết Cognito không khớp");
		}
	}

	// ==================== KIỂM TRA NHÓM ====================

	/**
	 * Không cho phép dùng chức năng quản lý khách hàng để khóa nhầm tài khoản ADMIN
	 * hoặc STAFF.
	 */
	private void kiemTraNhomKhachHang(String username) {

		Set<String> danhSachNhom = new HashSet<>();

		AdminListGroupsForUserRequest request = AdminListGroupsForUserRequest.builder().userPoolId(userPoolId)
				.username(username).build();

		for (var page : cognitoClient.adminListGroupsForUserPaginator(request)) {

			for (var group : page.groups()) {

				danhSachNhom.add(group.groupName());
			}
		}

		if (!danhSachNhom.contains("CUSTOMER") || danhSachNhom.contains("ADMIN") || danhSachNhom.contains("STAFF")) {

			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Tài khoản Cognito không thuộc nhóm khách hàng hợp lệ");
		}
	}

	// ==================== XỬ LÝ NGOẠI LỆ ====================

	private ResponseStatusException xuLyLoiCognito(SdkException exception) {

		logger.error("COGNITO_CUSTOMER_ERROR: {}", exception.getClass().getSimpleName());

		if (exception instanceof AwsServiceException awsException && awsException.awsErrorDetails() != null) {

			logger.error("COGNITO_CUSTOMER_ERROR_CODE: {}", awsException.awsErrorDetails().errorCode());
		}

		return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
				"Không thể cập nhật trạng thái khách hàng trên AWS Cognito");
	}
}