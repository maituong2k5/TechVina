
package com.phoneshop.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.DonHang;

/**
 * Repository quản lý dữ liệu đơn hàng.
 */
public interface DonHangRepository extends JpaRepository<DonHang, Integer> {

}
