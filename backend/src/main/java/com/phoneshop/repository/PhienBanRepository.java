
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

import com.phoneshop.entity.PhienBan;

import jakarta.persistence.LockModeType;

/**
 * Repository quản lý phiên bản sản phẩm.
 */
@Repository
public interface PhienBanRepository extends JpaRepository<PhienBan, Integer> {

	/**
	 * Lấy danh sách phiên bản của một sản phẩm.
	 */
	List<PhienBan> findBySanPham_MaSPOrderByMaPBAsc(Integer maSP);

	/**
	 * Lấy danh sách phiên bản nổi bật thuộc các sản phẩm đang hoạt động.
	 */
	List<PhienBan> findByNoiBatTrueAndSanPham_TrangThaiTrueOrderByMaPBAsc();

	/**
	 * Tìm kiếm, lọc và phân trang phiên bản dành cho ADMIN và STAFF.
	 */
	@Query("""
			SELECT pb FROM PhienBan pb
			WHERE (:keyword IS NULL
			    OR LOWER(pb.sku)
			        LIKE LOWER(CONCAT('%', :keyword, '%'))
			    OR LOWER(pb.sanPham.tenSP)
			        LIKE LOWER(CONCAT('%', :keyword, '%')))
			AND (:maSP IS NULL
			    OR pb.sanPham.maSP = :maSP)
			AND (:maCHDL IS NULL
			    OR pb.cauHinhDungLuong.maCHDL = :maCHDL)
			AND (:maMauSac IS NULL
			    OR pb.mauSac.maMauSac = :maMauSac)
			AND (:maThiTruong IS NULL
			    OR pb.thiTruong.maThiTruong = :maThiTruong)
			AND (:noiBat IS NULL
			    OR pb.noiBat = :noiBat)
			""")
	Page<PhienBan> timKiemPhienBanQuanLy(@Param("keyword") String keyword, @Param("maSP") Integer maSP,
			@Param("maCHDL") Integer maCHDL, @Param("maMauSac") Integer maMauSac,
			@Param("maThiTruong") Integer maThiTruong, @Param("noiBat") Boolean noiBat, Pageable pageable);

	/**
	 * Kiểm tra SKU đã tồn tại hay chưa.
	 */
	boolean existsBySkuIgnoreCase(String sku);

	/**
	 * Kiểm tra trùng SKU khi cập nhật phiên bản. Loại trừ phiên bản đang được cập
	 * nhật.
	 */
	boolean existsBySkuIgnoreCaseAndMaPBNot(String sku, Integer maPB);

	/**
	 * Kiểm tra trùng tổ hợp sản phẩm, cấu hình dung lượng, màu sắc và thị trường.
	 */
	boolean existsBySanPham_MaSPAndCauHinhDungLuong_MaCHDLAndMauSac_MaMauSacAndThiTruong_MaThiTruong(Integer maSP,
			Integer maCHDL, Integer maMauSac, Integer maThiTruong);

	/**
	 * Kiểm tra trùng tổ hợp khi cập nhật phiên bản. Loại trừ phiên bản đang được
	 * cập nhật.
	 */
	boolean existsBySanPham_MaSPAndCauHinhDungLuong_MaCHDLAndMauSac_MaMauSacAndThiTruong_MaThiTruongAndMaPBNot(
			Integer maSP, Integer maCHDL, Integer maMauSac, Integer maThiTruong, Integer maPB);

	/**
	 * Khóa phiên bản sản phẩm khi cập nhật giá bán. Hạn chế xung đột khi nhiều nhân
	 * viên cùng cập nhật giá của một phiên bản.
	 *
	 * Phải được gọi bên trong Transaction.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT pb FROM PhienBan pb
			WHERE pb.maPB = :maPB
			""")
	Optional<PhienBan> findByMaPBForUpdate(@Param("maPB") Integer maPB);
}
