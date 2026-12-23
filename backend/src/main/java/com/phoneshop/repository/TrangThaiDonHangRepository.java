
package com.phoneshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.TrangThaiDonHang;

/**
 * Repository quản lý trạng thái đơn hàng.
 */
@Repository
public interface TrangThaiDonHangRepository extends JpaRepository<TrangThaiDonHang, Integer> {

	// Tìm trạng thái đơn hàng theo tên.
	Optional<TrangThaiDonHang> findByTenTrangThai(String tenTrangThai);

	// Lấy danh sách trạng thái theo thứ tự mã tăng dần.
	List<TrangThaiDonHang> findAllByOrderByMaTrangThaiAsc();
}
