package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.PhanBoTonKho;

/**
 * Repository quản lý phân bổ tồn kho của các chi tiết đơn hàng.
 */
public interface PhanBoTonKhoRepository extends JpaRepository<PhanBoTonKho, Integer> {

	// Lấy danh sách phân bổ theo mã chi tiết đơn hàng.
	List<PhanBoTonKho> findByChiTietDonHang_MaCTDH(Integer maCTDH);

	// Lấy toàn bộ phân bổ tồn kho của một đơn hàng.
	List<PhanBoTonKho> findByChiTietDonHang_DonHang_MaDH(Integer maDH);
}