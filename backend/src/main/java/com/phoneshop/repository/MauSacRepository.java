
package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.MauSac;

/**
 * Repository quản lý dữ liệu màu sắc sản phẩm.
 */
@Repository
public interface MauSacRepository extends JpaRepository<MauSac, Integer> {

	// Lấy danh sách màu sắc theo tên.
	List<MauSac> findAllByOrderByTenMauAsc();

	// Kiểm tra tên màu đã tồn tại hay chưa.
	boolean existsByTenMauIgnoreCase(String tenMau);
}
