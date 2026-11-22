
package com.phoneshop.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.ChiTietDonHang;

/**
 * Repository quản lý dữ liệu chi tiết đơn hàng.
 */
public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Integer> {

}
