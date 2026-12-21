package com.phoneshop.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

/**
 * Cấu hình AWS SDK để Backend quản lý tài khoản người dùng trên Amazon Cognito.
 */
@Configuration
public class AwsCognitoConfig {

	// Đọc AWS Region từ application.properties.
	@Value("${aws.region}")
	private String awsRegion;

	/**
	 * Khởi tạo Cognito Identity Provider Client.
	 *
	 * AWS SDK tự động tìm thông tin xác thực thông qua Default Credentials Provider
	 * Chain.
	 *
	 * Spring quản lý vòng đời của Bean và đóng kết nối khi ứng dụng dừng hoạt động.
	 */
	@Bean(destroyMethod = "close")
	public CognitoIdentityProviderClient cognitoIdentityProviderClient() {

		// Kiểm tra cấu hình AWS Region.
		if (awsRegion == null || awsRegion.isBlank()) {

			throw new IllegalStateException("Chưa cấu hình AWS Region");
		}

		// Khởi tạo AWS Cognito Client.
		return CognitoIdentityProviderClient.builder().region(Region.of(awsRegion.trim())).build();
	}
}