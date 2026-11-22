
package com.phoneshop.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.ThanhToan;

/**
 * Repository quản lý thông tin thanh toán của đơn hàng.
 */
public interface ThanhToanRepository extends JpaRepository<ThanhToan, Integer> {

}
