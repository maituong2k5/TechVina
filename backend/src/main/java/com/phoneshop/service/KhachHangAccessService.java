package com.phoneshop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.NhanVienRepository;

/**
 * Kiểm tra trạng thái tài khoản khách hàng khi xác thực Access Token từ AWS
 * Cognito.
 */
@Service
@Transactional(readOnly = true)
public class KhachHangAccessService {

	private final KhachHangRepository khachHangRepository;

	private final NhanVienRepository nhanVienRepository;

	// Constructor injection.
	public KhachHangAccessService(KhachHangRepository khachHangRepository, NhanVienRepository nhanVienRepository) {

		this.khachHangRepository = khachHangRepository;
		this.nhanVienRepository = nhanVienRepository;
	}

	/**
	 * Kiểm tra tài khoản khách hàng có được phép tiếp tục quá trình xác thực hay
	 * không.
	 */
	public boolean choPhepXacThuc(String cognitoSub) {

		// Kiểm tra định danh Cognito.
		if (cognitoSub == null || cognitoSub.isBlank()) {

			return false;
		}

		// Không cho phép CognitoSub của nhân viên
		// được sử dụng như tài khoản khách hàng.
		if (nhanVienRepository.findByCognitoSub(cognitoSub).isPresent()) {

			return false;
		}

		// Kiểm tra trạng thái khách hàng trong MySQL.
		return khachHangRepository
				.findByCognitoSub(cognitoSub).map(khachHang -> Boolean.TRUE.equals(khachHang.getTrangThai())
						&& khachHang.getVaiTro() != null && "CUSTOMER".equals(khachHang.getVaiTro().getTenVaiTro()))
				.orElse(true);
	}
}