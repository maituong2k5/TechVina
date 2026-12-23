package com.phoneshop.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.config.RoleConfig;
import com.phoneshop.entity.NhanVien;
import com.phoneshop.entity.VaiTro;
import com.phoneshop.repository.NhanVienRepository;

/**
 * Kiểm tra trạng thái hoạt động và vai trò
 * của nhân viên trong MySQL.
 */
@Service
@Transactional(readOnly = true)
public class NhanVienAccessService {

    private final NhanVienRepository nhanVienRepository;

    public NhanVienAccessService(
            NhanVienRepository nhanVienRepository) {

        this.nhanVienRepository = nhanVienRepository;
    }

    /**
     * Lấy vai trò nhân viên đang hoạt động.
     * Chỉ chấp nhận ADMIN hoặc STAFF.
     */
    public Optional<String> layVaiTroNhanVienDangHoatDong(
            String cognitoSub) {

        if (cognitoSub == null || cognitoSub.isBlank()) {

            return Optional.empty();
        }

        return nhanVienRepository
                .findByCognitoSubAndTrangThai(cognitoSub, true)
                .map(NhanVien::getVaiTro)
                .map(VaiTro::getTenVaiTro)
                .filter(vaiTro ->
                        RoleConfig.ADMIN.equals(vaiTro)
                        || RoleConfig.STAFF.equals(vaiTro));
    }

    /**
     * Kiểm tra tài khoản nhân viên đang hoạt động.
     */
    public NhanVien kiemTraNhanVienHoatDong(String cognitoSub) {

        if (cognitoSub == null || cognitoSub.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Không xác định được tài khoản");
        }

        return nhanVienRepository
                .findByCognitoSubAndTrangThai(cognitoSub, true)
                .filter(nhanVien ->
                        nhanVien.getVaiTro() != null
                        && (
                            RoleConfig.ADMIN.equals(
                                nhanVien.getVaiTro().getTenVaiTro())
                            || RoleConfig.STAFF.equals(
                                nhanVien.getVaiTro().getTenVaiTro())
                        ))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Tài khoản nhân viên không tồn tại, "
                        + "đã bị khóa hoặc không có quyền"));
    }
}