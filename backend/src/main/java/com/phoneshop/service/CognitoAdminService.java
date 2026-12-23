package com.phoneshop.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AliasExistsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.DeliveryMediumType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.MessageActionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserStatusType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UsernameExistsException;

/**
 * Service quản lý tài khoản nhân viên trên AWS Cognito.
 */
@Service
public class CognitoAdminService {

	private static final Logger logger = LoggerFactory.getLogger(CognitoAdminService.class);

	private static final String STAFF_GROUP = "STAFF";

	private static final String ADMIN_GROUP = "ADMIN";

	private final CognitoIdentityProviderClient cognitoClient;

	private final String userPoolId;

	// Constructor Injection.
	public CognitoAdminService(CognitoIdentityProviderClient cognitoClient,
			@Value("${cognito.user-pool-id}") String userPoolId) {

		this.cognitoClient = cognitoClient;
		this.userPoolId = userPoolId;
	}

	/**
	 * Thông tin tài khoản Cognito vừa tạo. Chỉ sử dụng nội bộ trong Backend.
	 */
	public record TaiKhoanCognitoMoi(String username, String cognitoSub) {
	}

	// ==================== TẠO NHÂN VIÊN ====================

	/**
	 * Tạo tài khoản nhân viên trên Cognito. Chưa gửi email mời cho đến khi lưu
	 * MySQL thành công.
	 */
	public TaiKhoanCognitoMoi taoTaiKhoanNhanVien(String email, String hoTen) {

		if (email == null || email.isBlank() || hoTen == null || hoTen.isBlank()) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin nhân viên không hợp lệ");
		}

		String emailChuanHoa = email.trim().toLowerCase(Locale.ROOT);

		UserType user;

		try {

			// Tạo tài khoản mới trên Cognito.
			user = cognitoClient.adminCreateUser(request -> request.userPoolId(userPoolId).username(emailChuanHoa)
					.messageAction(MessageActionType.SUPPRESS).forceAliasCreation(false)
					.userAttributes(AttributeType.builder().name("email").value(emailChuanHoa).build(),

							AttributeType.builder().name("name").value(hoTen.trim()).build()))
					.user();

		} catch (UsernameExistsException | AliasExistsException e) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Tài khoản đã tồn tại trên Cognito");

		} catch (SdkException e) {

			throw xuLyLoiCognito(e);
		}

		// Kiểm tra kết quả trả về.
		if (user == null || user.username() == null || user.username().isBlank()) {

			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cognito không trả về thông tin tài khoản");
		}

		// Lấy định danh duy nhất của người dùng.
		String cognitoSub = layCognitoSub(user.attributes());

		TaiKhoanCognitoMoi taiKhoan = new TaiKhoanCognitoMoi(user.username(), cognitoSub);

		try {

			// Kiểm tra nhóm của tài khoản vừa tạo.
			Set<String> danhSachNhom = layDanhSachNhom(taiKhoan.username());

			if (danhSachNhom.contains(ADMIN_GROUP) || danhSachNhom.contains("CUSTOMER")) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Tài khoản có nhóm quyền không phù hợp");
			}

			// Gán nhóm STAFF cho tài khoản vừa tạo.
			cognitoClient.adminAddUserToGroup(
					request -> request.userPoolId(userPoolId).username(taiKhoan.username()).groupName(STAFF_GROUP));

			return taiKhoan;

		} catch (RuntimeException e) {

			// Nếu gán quyền thất bại, thử dọn tài khoản vừa tạo.
			try {

				xoaTaiKhoanVuaTao(taiKhoan);

			} catch (RuntimeException cleanupException) {

				logger.error("Không thể dọn tài khoản Cognito vừa tạo. " + "Cần kiểm tra lại trên AWS.");
			}

			if (e instanceof SdkException sdkException) {
				throw xuLyLoiCognito(sdkException);
			}

			throw e;
		}
	}

	// ==================== GỬI EMAIL MỜI ====================

	/**
	 * Gửi email mời sau khi đã lưu nhân viên vào MySQL.
	 */
	public void guiLoiMoiNhanVien(String cognitoSub, String email) {

		try {

			AdminGetUserResponse user = kiemTraTaiKhoanStaff(cognitoSub, email);

			if (!Boolean.TRUE.equals(user.enabled()) || user.userStatus() != UserStatusType.FORCE_CHANGE_PASSWORD) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Tài khoản không ở trạng thái nhận lời mời");
			}

			cognitoClient.adminCreateUser(request -> request.userPoolId(userPoolId).username(user.username())
					.messageAction(MessageActionType.RESEND).desiredDeliveryMediums(DeliveryMediumType.EMAIL));

		} catch (SdkException e) {

			throw xuLyLoiCognito(e);
		}
	}

	// ==================== KHÓA VÀ MỞ KHÓA ====================

	/**
	 * true: Mở khóa. false: Khóa tài khoản.
	 */
	public void capNhatTrangThaiNhanVien(String cognitoSub, String email, boolean trangThai) {

		try {

			AdminGetUserResponse user = kiemTraTaiKhoanStaff(cognitoSub, email);

			if (trangThai) {

				cognitoClient.adminEnableUser(request -> request.userPoolId(userPoolId).username(user.username()));

			} else {

				cognitoClient.adminDisableUser(request -> request.userPoolId(userPoolId).username(user.username()));
			}

		} catch (SdkException e) {

			throw xuLyLoiCognito(e);
		}
	}

	// ==================== KIỂM TRA TÀI KHOẢN ====================

	/**
	 * Xác định đúng tài khoản STAFF trước khi thao tác.
	 */
	private AdminGetUserResponse kiemTraTaiKhoanStaff(String cognitoSub, String email) {

		if (cognitoSub == null || cognitoSub.isBlank()) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Nhân viên chưa liên kết với Cognito");
		}

		AdminGetUserResponse user;

		try {

			// Ưu tiên tìm bằng CognitoSub.
			user = cognitoClient.adminGetUser(request -> request.userPoolId(userPoolId).username(cognitoSub));

		} catch (UserNotFoundException e) {

			// Hỗ trợ tìm bằng email nếu cấu hình User Pool cho phép.
			if (email == null || email.isBlank()) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Không tìm thấy tài khoản Cognito");
			}

			try {

				user = cognitoClient.adminGetUser(request -> request.userPoolId(userPoolId).username(email.trim()));

			} catch (UserNotFoundException notFound) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Không tìm thấy tài khoản Cognito");
			}
		}

		// Kiểm tra lại định danh để tránh thao tác nhầm tài khoản.
		String subThucTe = layCognitoSub(user.userAttributes());

		if (!cognitoSub.equals(subThucTe)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Định danh tài khoản Cognito không khớp");
		}

		Set<String> danhSachNhom = layDanhSachNhom(user.username());

		// Chỉ cho phép quản lý STAFF, không thao tác ADMIN.
		if (!danhSachNhom.contains(STAFF_GROUP) || danhSachNhom.contains(ADMIN_GROUP)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Tài khoản Cognito không phải STAFF hợp lệ");
		}

		return user;
	}

	// ==================== LẤY DANH SÁCH NHÓM ====================

	private Set<String> layDanhSachNhom(String username) {

		Set<String> danhSachNhom = new HashSet<>();

		cognitoClient.adminListGroupsForUserPaginator(request -> request.userPoolId(userPoolId).username(username))
				.forEach(response -> response.groups().forEach(group -> danhSachNhom.add(group.groupName())));

		return danhSachNhom;
	}

	// ==================== LẤY COGNITO SUB ====================

	private String layCognitoSub(List<AttributeType> attributes) {

		return attributes.stream().filter(attribute -> "sub".equals(attribute.name())).map(AttributeType::value)
				.filter(value -> value != null && !value.isBlank()).findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không tìm thấy CognitoSub"));
	}

	// ==================== XỬ LÝ TẠO TÀI KHOẢN THẤT BẠI ====================

	/**
	 * Chỉ sử dụng để dọn tài khoản vừa tạo khi quá trình tạo nhân viên thất bại.
	 *
	 * Không cung cấp API xóa tài khoản này cho Frontend.
	 */
	public void xoaTaiKhoanVuaTao(TaiKhoanCognitoMoi taiKhoan) {

		try {

			AdminGetUserResponse user = cognitoClient
					.adminGetUser(request -> request.userPoolId(userPoolId).username(taiKhoan.username()));

			String subThucTe = layCognitoSub(user.userAttributes());

			if (!taiKhoan.cognitoSub().equals(subThucTe) || user.userStatus() != UserStatusType.FORCE_CHANGE_PASSWORD
					|| layDanhSachNhom(user.username()).contains(ADMIN_GROUP)) {

				throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể tự động dọn tài khoản Cognito");
			}

			cognitoClient.adminDeleteUser(request -> request.userPoolId(userPoolId).username(user.username()));

		} catch (UserNotFoundException e) {

			// Tài khoản đã không còn tồn tại.

		} catch (SdkException e) {

			throw xuLyLoiCognito(e);
		}
	}

	// ==================== XỬ LÝ LỖI AWS ====================

	private ResponseStatusException xuLyLoiCognito(SdkException exception) {

		logger.error("COGNITO_ERROR_TYPE: {}", exception.getClass().getSimpleName());

		if (exception instanceof software.amazon.awssdk.awscore.exception.AwsServiceException awsException) {

			if (awsException.awsErrorDetails() != null) {
				logger.error("COGNITO_ERROR_CODE: {}", awsException.awsErrorDetails().errorCode());
			}

			logger.error("COGNITO_HTTP_STATUS: {}", awsException.statusCode());

		} else {

			String message = String.valueOf(exception.getMessage()).toLowerCase(java.util.Locale.ROOT);

			if (message.contains("unable to load credentials") || message.contains("unable to load aws credentials")) {

				logger.error("COGNITO_ERROR: Không tìm thấy AWS Credentials");
			}

			if (exception.getCause() != null) {
				logger.error("COGNITO_CAUSE: {}", exception.getCause().getClass().getSimpleName());
			}
		}

		return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không thể thực hiện thao tác trên AWS Cognito");
	}
}