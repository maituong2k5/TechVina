
package com.phoneshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.phoneshop.entity.DonHang;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý dữ liệu đơn hàng.
 */
public interface DonHangRepository extends JpaRepository<DonHang, Integer> {

	// CUSTOMER: Lấy danh sách đơn hàng của khách hàng.
	List<DonHang> findByKhachHang_MaKHOrderByNgayDatDescMaDHDesc(Integer maKH);

	// STAFF / ADMIN: Lấy danh sách tất cả đơn hàng.
	List<DonHang> findAllByOrderByNgayDatDescMaDHDesc();

	// Khóa đơn hàng trong quá trình cập nhật trạng thái.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT dh FROM DonHang dh WHERE dh.maDH = :maDH")
	Optional<DonHang> findByMaDHForUpdate(@Param("maDH") Integer maDH);

	// STAFF / ADMIN: Tìm kiếm, lọc và phân trang đơn hàng.
	@Query("""
			SELECT dh FROM DonHang dh
			WHERE (:maTrangThai IS NULL
			    OR dh.trangThaiDonHang.maTrangThai = :maTrangThai)
			AND (
			    :keyword = ''
			    OR CAST(dh.maDH AS string) = :keyword
			    OR LOWER(dh.hoTenNguoiNhan)
			        LIKE LOWER(CONCAT('%', :keyword, '%'))
			    OR dh.soDienThoaiNguoiNhan
			        LIKE CONCAT('%', :keyword, '%')
			)
			ORDER BY dh.ngayDat DESC, dh.maDH DESC
			""")
	Page<DonHang> timKiemDonHang(@Param("keyword") String keyword, @Param("maTrangThai") Integer maTrangThai,
			Pageable pageable);

	// Thống kê số lượng đơn hàng theo từng trạng thái.
	@Query("""
			SELECT dh.trangThaiDonHang.maTrangThai, COUNT(dh)
			FROM DonHang dh
			GROUP BY dh.trangThaiDonHang.maTrangThai
			""")
	List<Object[]> thongKeTheoTrangThai();

}
