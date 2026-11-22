
package com.phoneshop.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.TrangThaiDonHang;

/**
 * Repository quản lý trạng thái đơn hàng.
 */
public interface TrangThaiDonHangRepository extends JpaRepository<TrangThaiDonHang, Integer> {

	// Tìm trạng thái đơn hàng theo tên.
	Optional<TrangThaiDonHang> findByTenTrangThai(String tenTrangThai);
}
