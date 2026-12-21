
package com.phoneshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.LichSuGia;

/**
 * Repository quản lý lịch sử giá bán của các phiên bản sản phẩm.
 */
@Repository
public interface LichSuGiaRepository extends JpaRepository<LichSuGia, Integer> {

	/**
	 * Lấy mức giá hiện tại của một phiên bản sản phẩm. Mức giá hiện tại có
	 * NgayKetThuc = NULL.
	 *
	 * Giữ nguyên phương thức phục vụ chức năng mua hàng.
	 */
	Optional<LichSuGia> findFirstByPhienBan_MaPBAndNgayKetThucIsNull(Integer maPB);

	/**
	 * Lấy lịch sử giá của một phiên bản sản phẩm. Sắp xếp từ thời điểm mới nhất đến
	 * cũ nhất.
	 */
	Page<LichSuGia> findByPhienBan_MaPBOrderByNgayBatDauDesc(Integer maPB, Pageable pageable);

	/**
	 * Lấy toàn bộ bản ghi giá chưa kết thúc của một phiên bản sản phẩm.
	 *
	 * Dùng để kiểm tra tính nhất quán của dữ liệu.
	 */
	List<LichSuGia> findByPhienBan_MaPBAndNgayKetThucIsNull(Integer maPB);

	/**
	 * Tìm kiếm, lọc và phân trang giá bán hiện tại dành cho ADMIN và STAFF.
	 */
	@Query("""
			SELECT lsg FROM LichSuGia lsg
			WHERE lsg.ngayKetThuc IS NULL
			AND (:maSP IS NULL
			    OR lsg.phienBan.sanPham.maSP = :maSP)
			AND (:maPB IS NULL
			    OR lsg.phienBan.maPB = :maPB)
			AND (:keyword IS NULL
			    OR LOWER(lsg.phienBan.sku)
			        LIKE LOWER(CONCAT('%', :keyword, '%'))
			    OR LOWER(lsg.phienBan.sanPham.tenSP)
			        LIKE LOWER(CONCAT('%', :keyword, '%')))
			""")
	Page<LichSuGia> timKiemGiaHienTai(@Param("keyword") String keyword, @Param("maSP") Integer maSP,
			@Param("maPB") Integer maPB, Pageable pageable);
}
