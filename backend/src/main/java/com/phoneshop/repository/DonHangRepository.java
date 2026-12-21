
package com.phoneshop.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.DonHang;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý dữ liệu đơn hàng.
 */
@Repository
public interface DonHangRepository extends JpaRepository<DonHang, Integer> {

	// ==================== CUSTOMER ====================

	// Lấy danh sách đơn hàng của khách hàng.
	List<DonHang> findByKhachHang_MaKHOrderByNgayDatDescMaDHDesc(Integer maKH);

	// ==================== ADMIN / STAFF ====================

	// Tìm kiếm, lọc và phân trang đơn hàng.
	@Query("""
			SELECT dh
			FROM DonHang dh
			WHERE (
			    :keyword IS NULL
			    OR LOWER(dh.hoTenNguoiNhan)
			        LIKE LOWER(CONCAT('%', :keyword, '%'))
			    OR dh.soDienThoaiNguoiNhan
			        LIKE CONCAT('%', :keyword, '%')
			)
			AND (
			    :maDH IS NULL
			    OR dh.maDH = :maDH
			)
			AND (
			    :maTrangThai IS NULL
			    OR dh.trangThaiDonHang.maTrangThai = :maTrangThai
			)
			AND (
			    :maKH IS NULL
			    OR dh.khachHang.maKH = :maKH
			)
			AND (
			    :tuNgay IS NULL
			    OR dh.ngayDat >= :tuNgay
			)
			AND (
			    :denNgay IS NULL
			    OR dh.ngayDat < :denNgay
			)
			""")
	Page<DonHang> timKiemDonHangQuanLy(@Param("keyword") String keyword, @Param("maDH") Integer maDH,
			@Param("maTrangThai") Integer maTrangThai, @Param("maKH") Integer maKH,
			@Param("tuNgay") LocalDateTime tuNgay, @Param("denNgay") LocalDateTime denNgay, Pageable pageable);

	// Khóa đơn hàng khi thực hiện cập nhật trạng thái.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT dh
			FROM DonHang dh
			WHERE dh.maDH = :maDH
			""")
	Optional<DonHang> findByMaDHForUpdate(@Param("maDH") Integer maDH);

	// Đếm số lượng đơn hàng theo trạng thái.
	long countByTrangThaiDonHang_MaTrangThai(Integer maTrangThai);
}
