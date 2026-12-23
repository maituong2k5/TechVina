package com.phoneshop.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.ChiTietDonHang;

/**
 * Repository quản lý dữ liệu chi tiết đơn hàng.
 */
@Repository
public interface ChiTietDonHangRepository extends JpaRepository<ChiTietDonHang, Integer> {

	// Lấy danh sách sản phẩm thuộc đơn hàng.
	List<ChiTietDonHang> findByDonHang_MaDHOrderByMaCTDHAsc(Integer maDH);

	// Kiểm tra phiên bản đã phát sinh đơn hàng hay chưa.
	boolean existsByPhienBan_MaPB(Integer maPB);

	// Đếm số dòng sản phẩm trong đơn hàng.
	long countByDonHang_MaDH(Integer maDH);

    // Lấy trước các quan hệ cần cho thẻ sản phẩm, tránh truy vấn riêng từng màu và dung lượng.
    @EntityGraph(attributePaths = {"phienBan.sanPham.danhMuc", "phienBan.mauSac",
        "phienBan.cauHinhDungLuong.rom", "donHang"})
    List<ChiTietDonHang> findByDonHang_MaDHInOrderByMaCTDHAsc(List<Integer> ids);
}
