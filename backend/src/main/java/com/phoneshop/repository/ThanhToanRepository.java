
package com.phoneshop.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.ThanhToan;

/**
 * Repository quản lý thông tin thanh toán của đơn hàng.
 */
public interface ThanhToanRepository extends JpaRepository<ThanhToan, Integer> {

	// Tìm thông tin thanh toán theo mã đơn hàng.
	Optional<ThanhToan> findByDonHang_MaDH(Integer maDH);

}
