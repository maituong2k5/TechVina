
package com.phoneshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.entity.NhanVien;
import com.phoneshop.repository.NhanVienRepository;

/**
 * Service kiểm tra quyền hoạt động của tài khoản nhân viên và quản trị viên
 * trong MySQL.
 */
@Service
public class NhanVienAccessService {

	private final NhanVienRepository nhanVienRepository;

	public NhanVienAccessService(NhanVienRepository nhanVienRepository) {
		this.nhanVienRepository = nhanVienRepository;
	}

	/**
	 * Kiểm tra tài khoản nhân viên đang hoạt động thông qua Cognito Sub đã được xác
	 * thực.
	 */
	public NhanVien kiemTraNhanVienHoatDong(String cognitoSub) {

		// Kiểm tra định danh tài khoản.
		if (cognitoSub == null || cognitoSub.isBlank()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Không xác định được tài khoản");
		}

		// Tìm nhân viên đã liên kết Cognito
		// và đang hoạt động trong MySQL.
		return nhanVienRepository.findByCognitoSubAndTrangThai(cognitoSub, true)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
						"Tài khoản nhân viên không tồn tại hoặc đã bị khóa"));
	}
}
