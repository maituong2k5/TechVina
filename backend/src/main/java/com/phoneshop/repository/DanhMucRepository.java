package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phoneshop.entity.DanhMuc;

public interface DanhMucRepository extends JpaRepository<DanhMuc, Integer> {

	// Lấy danh mục đang hoạt động dành cho khách hàng
	List<DanhMuc> findByTrangThaiTrueOrderByThuTuHienThiAsc();

	// Lấy tất cả danh mục theo thứ tự hiển thị
	List<DanhMuc> findAllByOrderByThuTuHienThiAsc();

	// Tìm kiếm danh mục theo tên
	List<DanhMuc> findByTenDanhMucContainingIgnoreCase(String tenDanhMuc);

	// Kiểm tra tên danh mục đã tồn tại khi thêm mới
	boolean existsByTenDanhMucIgnoreCase(String tenDanhMuc);

	// Kiểm tra trùng tên khi cập nhật danh mục
	boolean existsByTenDanhMucIgnoreCaseAndMaDanhMucNot(String tenDanhMuc, Integer maDanhMuc);
}