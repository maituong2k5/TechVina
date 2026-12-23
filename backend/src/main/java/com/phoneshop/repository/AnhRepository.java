package com.phoneshop.repository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.Anh;

@Repository
public interface AnhRepository extends JpaRepository<Anh, Integer> {
	  /**
     * Lấy danh sách ảnh của một phiên bản.
     * Sắp xếp theo thứ tự hiển thị tăng dần.
     */
    boolean existsByDuongDanAnh(String duongDanAnh);

    List<Anh> findByPhienBan_MaPBOrderByThuTuHienThiAsc(Integer maPB);

    interface Cover {
        Integer getVariantId();
        String getUrl();
    }

    // Lấy một ảnh cho mỗi phiên bản. Nếu trùng thứ tự thì ưu tiên mã ảnh nhỏ hơn.
    @Query(value = """
        SELECT MaPB AS variantId, DuongDanAnh AS url FROM (
            SELECT MaPB, DuongDanAnh, ROW_NUMBER() OVER (
                PARTITION BY MaPB ORDER BY ThuTuHienThi, MaAnh
            ) AS positionInVariant
            FROM anh WHERE MaPB IN (:ids)
        ) ranked WHERE positionInVariant = 1
        """, nativeQuery = true)
    List<Cover> findCovers(@Param("ids") List<Integer> ids);
}
