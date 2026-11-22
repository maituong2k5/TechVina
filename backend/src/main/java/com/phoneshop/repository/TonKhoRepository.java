package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.TonKho;

import jakarta.persistence.LockModeType;

@Repository
public interface TonKhoRepository extends JpaRepository<TonKho, Integer> {
	/**
	 * Tính tổng số lượng tồn của một phiên bản tại tất cả các kho.
	 */
	@Query("""
			    SELECT COALESCE(SUM(tk.soLuongTon), 0)
			    FROM TonKho tk
			    WHERE tk.phienBan.maPB = :maPB
			""")
	Long tinhTongSoLuongTon(@Param("maPB") Integer maPB);

	/**
	 * Khóa các bản ghi tồn kho của một phiên bản sản phẩm để tránh nhiều đơn hàng
	 * cùng trừ tồn kho.
	 *
	 * Phải gọi trong transaction. Sắp xếp theo mã tồn kho để giảm nguy cơ deadlock.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			    SELECT tk
			    FROM TonKho tk
			    WHERE tk.phienBan.maPB = :maPB
			    ORDER BY tk.maTonKho ASC
			""")
	List<TonKho> findByMaPBForUpdate(@Param("maPB") Integer maPB);
}
