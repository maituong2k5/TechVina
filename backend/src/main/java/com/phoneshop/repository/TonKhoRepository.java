package com.phoneshop.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.TonKho;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý tồn kho của các phiên bản sản phẩm.
 */
@Repository
public interface TonKhoRepository extends JpaRepository<TonKho, Integer> {

	/**
	 * Tính tổng số lượng tồn của một phiên bản tại tất cả các kho.
	 *
	 * Giữ nguyên phương thức phục vụ khách hàng.
	 */
	@Query("""
			SELECT COALESCE(SUM(tk.soLuongTon), 0)
			FROM TonKho tk
			WHERE tk.phienBan.maPB = :maPB
			""")
	Long tinhTongSoLuongTon(@Param("maPB") Integer maPB);

	/**
	 * Khóa các bản ghi tồn kho của một phiên bản để tránh nhiều đơn hàng cùng trừ
	 * tồn kho.
	 *
	 * Phải gọi trong Transaction. Sắp xếp theo mã tồn kho để giảm nguy cơ deadlock.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT tk
			FROM TonKho tk
			WHERE tk.phienBan.maPB = :maPB
			ORDER BY tk.maTonKho ASC
			""")
	List<TonKho> findByMaPBForUpdate(@Param("maPB") Integer maPB);

	/**
	 * Tìm kiếm, lọc và phân trang tồn kho dành cho ADMIN và STAFF.
	 */
	@Query("""
			SELECT tk FROM TonKho tk
			WHERE (:keyword IS NULL
			    OR LOWER(tk.phienBan.sku)
			        LIKE LOWER(CONCAT('%', :keyword, '%'))
			    OR LOWER(tk.phienBan.sanPham.tenSP)
			        LIKE LOWER(CONCAT('%', :keyword, '%')))
			AND (:maKho IS NULL
			    OR tk.kho.maKho = :maKho)
			AND (:maPB IS NULL
			    OR tk.phienBan.maPB = :maPB)
			AND (:maSP IS NULL
			    OR tk.phienBan.sanPham.maSP = :maSP)
			AND (:soLuongMin IS NULL
			    OR tk.soLuongTon >= :soLuongMin)
			AND (:soLuongMax IS NULL
			    OR tk.soLuongTon <= :soLuongMax)
			""")
	Page<TonKho> timKiemTonKhoQuanLy(@Param("keyword") String keyword, @Param("maKho") Integer maKho,
			@Param("maPB") Integer maPB, @Param("maSP") Integer maSP, @Param("soLuongMin") Integer soLuongMin,
			@Param("soLuongMax") Integer soLuongMax, Pageable pageable);

	/**
	 * Lấy danh sách tồn kho của một phiên bản tại tất cả các kho.
	 */
	List<TonKho> findByPhienBan_MaPBOrderByMaTonKhoAsc(Integer maPB);

	/**
	 * Tìm bản ghi tồn kho theo kho và phiên bản.
	 */
	Optional<TonKho> findByKho_MaKhoAndPhienBan_MaPB(Integer maKho, Integer maPB);

	/**
	 * Kiểm tra phiên bản đã có bản ghi tồn kho tại kho hàng hay chưa.
	 */
	boolean existsByKho_MaKhoAndPhienBan_MaPB(Integer maKho, Integer maPB);

	/**
	 * Khóa một bản ghi tồn kho khi nhập hàng hoặc điều chỉnh số lượng tồn.
	 *
	 * Phải được gọi bên trong Transaction.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT tk FROM TonKho tk
			WHERE tk.maTonKho = :maTonKho
			""")
	Optional<TonKho> findByMaTonKhoForUpdate(@Param("maTonKho") Integer maTonKho);

    interface StockTotal {
        Integer getVariantId();
        Long getQuantity();
    }

    // Lấy tổng tồn cho toàn bộ giỏ, phiên bản ngừng bán sẽ không có trong kết quả.
    @Query(value = """
        SELECT p.MaPB AS variantId, SUM(t.SoLuongTon) AS quantity
        FROM phienban p JOIN sanpham s ON p.MaSP=s.MaSP AND s.TrangThai=1
        JOIN tonkho t ON p.MaPB=t.MaPB
        WHERE p.MaPB IN (:ids) GROUP BY p.MaPB
        """, nativeQuery = true)
    java.util.List<StockTotal> stockForCart(@Param("ids") java.util.Set<Integer> ids);
}
