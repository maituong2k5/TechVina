
package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.Kho;

/**
 * Repository quản lý dữ liệu kho hàng.
 */
@Repository
public interface KhoRepository extends JpaRepository<Kho, Integer> {

	/**
	 * Lấy danh sách kho hàng, sắp xếp theo tên kho tăng dần.
	 */
	List<Kho> findAllByOrderByTenKhoAsc();
}
