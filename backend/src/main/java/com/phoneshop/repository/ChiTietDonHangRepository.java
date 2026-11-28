
package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.ChiTietDonHang;

/**
 * Repository quản lý dữ liệu chi tiết đơn hàng.
 */
public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Integer> {

	List<ChiTietDonHang> findByDonHang_MaDHOrderByMaCTDHAsc(Integer maDH);

}
