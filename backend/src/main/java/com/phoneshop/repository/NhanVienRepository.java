package com.phoneshop.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.NhanVien;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý dữ liệu nhân viên.
 */
@Repository
public interface NhanVienRepository extends JpaRepository<NhanVien, Integer> {

	// ==================== XÁC THỰC ====================

	// Tìm nhân viên theo email khi đăng nhập.
	Optional<NhanVien> findByEmail(String email);

	// Kiểm tra email đã tồn tại hay chưa.
	boolean existsByEmail(String email);

	// Tìm nhân viên theo CognitoSub.
	Optional<NhanVien> findByCognitoSub(String cognitoSub);

	// Tìm nhân viên đang hoạt động theo CognitoSub.
	Optional<NhanVien> findByCognitoSubAndTrangThai(String cognitoSub, Boolean trangThai);

	// ==================== QUẢN LÝ NHÂN VIÊN ====================

	/**
	 * Tìm kiếm, lọc trạng thái và phân trang nhân viên.
	 *
	 * Chỉ lấy tài khoản có vai trò STAFF. Không lấy tài khoản ADMIN.
	 */
	@Query("""
			SELECT nv
			FROM NhanVien nv
			WHERE nv.vaiTro.tenVaiTro = 'STAFF'
			  AND (
			      :trangThai IS NULL
			      OR nv.trangThai = :trangThai
			  )
			  AND (
			      :keyword IS NULL
			      OR LOCATE(LOWER(:keyword), LOWER(nv.hoTen)) > 0
			      OR LOCATE(LOWER(:keyword), LOWER(nv.email)) > 0
			  )
			""")
	Page<NhanVien> timKiemNhanVienQuanLy(@Param("keyword") String keyword, @Param("trangThai") Boolean trangThai,
			Pageable pageable);

	/**
	 * Lấy thông tin chi tiết nhân viên theo mã.
	 *
	 * Chỉ cho phép lấy tài khoản STAFF.
	 */
	@Query("""
			SELECT nv
			FROM NhanVien nv
			WHERE nv.maNhanVien = :maNhanVien
			  AND nv.vaiTro.tenVaiTro = 'STAFF'
			""")
	Optional<NhanVien> timNhanVienStaffTheoMa(@Param("maNhanVien") Integer maNhanVien);

	/**
	 * Khóa bản ghi nhân viên trước khi cập nhật.
	 *
	 * Sử dụng khi: - Cập nhật thông tin nhân viên. - Khóa tài khoản. - Mở khóa tài
	 * khoản.
	 *
	 * Phải được gọi bên trong Transaction.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT nv
			FROM NhanVien nv
			WHERE nv.maNhanVien = :maNhanVien
			  AND nv.vaiTro.tenVaiTro = 'STAFF'
			""")
	Optional<NhanVien> findByMaNhanVienForUpdate(@Param("maNhanVien") Integer maNhanVien);
}