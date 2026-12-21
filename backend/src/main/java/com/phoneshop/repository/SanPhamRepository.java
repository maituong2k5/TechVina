
package com.phoneshop.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.SanPham;

/**
 * Repository dùng để thao tác với bảng SanPham.
 */
@Repository
public interface SanPhamRepository extends JpaRepository<SanPham, Integer> {

	/**
	 * Tìm sản phẩm theo mã sản phẩm, đồng thời lấy thông tin hãng và danh mục.
	 */
	@Query("""
			SELECT sp
			FROM SanPham sp
			JOIN FETCH sp.hang
			JOIN FETCH sp.danhMuc
			WHERE sp.maSP = :maSP
			""")
	Optional<SanPham> timSanPhamChiTiet(@Param("maSP") Integer maSP);

	// ==========================================
	// QUẢN LÝ SẢN PHẨM - ADMIN VÀ STAFF
	// ==========================================

	/**
	 * Tìm kiếm, lọc và phân trang sản phẩm.
	 */
	@Query("""
			SELECT sp
			FROM SanPham sp
			WHERE (
			    :keyword IS NULL
			    OR LOWER(sp.tenSP) LIKE
			        LOWER(CONCAT('%', :keyword, '%'))
			    OR LOWER(sp.maModel) LIKE
			        LOWER(CONCAT('%', :keyword, '%'))
			)
			AND (
			    :maDanhMuc IS NULL
			    OR sp.danhMuc.maDanhMuc = :maDanhMuc
			)
			AND (
			    :maHang IS NULL
			    OR sp.hang.maHang = :maHang
			)
			AND (
			    :trangThai IS NULL
			    OR sp.trangThai = :trangThai
			)
			""")
	Page<SanPham> timKiemSanPhamQuanLy(@Param("keyword") String keyword, @Param("maDanhMuc") Integer maDanhMuc,
			@Param("maHang") Integer maHang, @Param("trangThai") Boolean trangThai, Pageable pageable);

	/**
	 * Kiểm tra tên sản phẩm đã tồn tại hay chưa. Sử dụng khi thêm sản phẩm mới.
	 */
	boolean existsByTenSPIgnoreCase(String tenSP);

	/**
	 * Kiểm tra trùng tên sản phẩm, ngoại trừ sản phẩm đang được cập nhật.
	 */
	boolean existsByTenSPIgnoreCaseAndMaSPNot(String tenSP, Integer maSP);

	/**
	 * Đếm số lượng sản phẩm theo trạng thái. Sử dụng cho Dashboard quản trị.
	 */
	long countByTrangThai(Boolean trangThai);
}
