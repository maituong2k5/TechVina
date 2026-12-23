
package com.phoneshop.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.ThanhToan;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý thông tin thanh toán của đơn hàng.
 */
@Repository
public interface ThanhToanRepository extends JpaRepository<ThanhToan, Integer> {

	// Lấy thông tin thanh toán theo mã đơn hàng.
	Optional<ThanhToan> findByDonHang_MaDH(Integer maDH);

	// Khóa bản ghi thanh toán khi thực hiện cập nhật.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT tt
			FROM ThanhToan tt
			WHERE tt.donHang.maDH = :maDH
			""")
	Optional<ThanhToan> findByMaDHForUpdate(@Param("maDH") Integer maDH);

	// Kiểm tra đơn hàng đã có thông tin thanh toán.
	boolean existsByDonHang_MaDH(Integer maDH);

	// Đếm số bản ghi theo trạng thái thanh toán.
	long countByTrangThai(String trangThai);
}
