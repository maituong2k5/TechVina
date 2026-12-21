package com.phoneshop.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.config.RoleConfig;
import com.phoneshop.entity.NhanVien;
import com.phoneshop.entity.VaiTro;
import com.phoneshop.repository.NhanVienRepository;

/**
 * Kiểm tra trạng thái hoạt động và vai trò của nhân viên trong MySQL.
 */
@Service
@Transactional(readOnly = true)
public class NhanVienAccessService {

	private final NhanVienRepository nhanVienRepository;

	// Constructor Injection.
	public NhanVienAccessService(NhanVienRepository nhanVienRepository) {

		this.nhanVienRepository = nhanVienRepository;
	}

	/**
	 * Lấy vai trò của nhân viên đang hoạt động dựa trên CognitoSub.
	 *
	 * Chỉ chấp nhận ADMIN hoặc STAFF.
	 */
	public Optional<String> layVaiTroNhanVienDangHoatDong(String cognitoSub) {

		// Kiểm tra định danh.
		if (cognitoSub == null || cognitoSub.isBlank()) {

			return Optional.empty();
		}

		// Tìm nhân viên đang hoạt động trong MySQL.
		return nhanVienRepository.findByCognitoSubAndTrangThai(cognitoSub, true)

				// Lấy thông tin vai trò.
				.map(NhanVien::getVaiTro)

				// Lấy tên vai trò.
				.map(VaiTro::getTenVaiTro)

				// Chỉ chấp nhận ADMIN hoặc STAFF.
				.filter(vaiTro -> RoleConfig.ADMIN.equals(vaiTro) || RoleConfig.STAFF.equals(vaiTro));
	}
}