
package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.Hang;

public interface HangRepository extends JpaRepository<Hang, Integer> {

	// Lấy danh sách hãng theo thứ tự tên
	List<Hang> findAllByOrderByTenHangAsc();

	// Tìm kiếm hãng theo tên
	List<Hang> findByTenHangContainingIgnoreCase(String tenHang);

	// Kiểm tra tên hãng đã tồn tại
	boolean existsByTenHangIgnoreCase(String tenHang);
}
