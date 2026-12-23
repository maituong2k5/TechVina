package com.phoneshop.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.KhachHang;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý dữ liệu khách hàng.
 */
@Repository
public interface KhachHangRepository extends JpaRepository<KhachHang, Integer> {

	// ==================== XÁC THỰC ====================

	// Tìm khách hàng theo email và trạng thái.
	Optional<KhachHang> findByEmailAndTrangThai(String email, Boolean trangThai);

	// Tìm khách hàng theo email.
	Optional<KhachHang> findByEmail(String email);

	// Kiểm tra email đã tồn tại.
	boolean existsByEmail(String email);

	// Kiểm tra số điện thoại đã tồn tại.
	boolean existsBySoDienThoai(String soDienThoai);

	// Tìm khách hàng theo CognitoSub.
	Optional<KhachHang> findByCognitoSub(String cognitoSub);

	// Tìm khách hàng theo CognitoSub và trạng thái.
	Optional<KhachHang> findByCognitoSubAndTrangThai(String cognitoSub, Boolean trangThai);

	// ==================== ADMIN ====================

	/**
	 * Tìm kiếm, lọc và phân trang khách hàng.
	 *
	 * Tìm theo họ tên, email hoặc số điện thoại. Chỉ lấy tài khoản có vai trò
	 * CUSTOMER.
	 */
	@Query("""
			SELECT kh
			FROM KhachHang kh
			WHERE kh.vaiTro.tenVaiTro = 'CUSTOMER'
			AND (
			    :keyword IS NULL
			    OR LOCATE(
			        LOWER(:keyword),
			        LOWER(kh.hoTen)
			    ) > 0
			    OR LOCATE(
			        LOWER(:keyword),
			        LOWER(kh.email)
			    ) > 0
			    OR LOCATE(
			        :keyword,
			        COALESCE(kh.soDienThoai, '')
			    ) > 0
			)
			AND (
			    :trangThai IS NULL
			    OR kh.trangThai = :trangThai
			)
			""")
	Page<KhachHang> timKiemKhachHangQuanLy(@Param("keyword") String keyword, @Param("trangThai") Boolean trangThai,
			Pageable pageable);

	/**
	 * Lấy thông tin khách hàng theo mã.
	 */
	@Query("""
			SELECT kh
			FROM KhachHang kh
			WHERE kh.maKH = :maKH
			AND kh.vaiTro.tenVaiTro = 'CUSTOMER'
			""")
	Optional<KhachHang> timKhachHangTheoMa(@Param("maKH") Integer maKH);

	/**
	 * Khóa bản ghi khách hàng trong transaction khi cập nhật trạng thái tài khoản.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT kh
			FROM KhachHang kh
			WHERE kh.maKH = :maKH
			AND kh.vaiTro.tenVaiTro = 'CUSTOMER'
			""")
	Optional<KhachHang> findByMaKHForUpdate(@Param("maKH") Integer maKH);

}