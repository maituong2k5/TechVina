package com.phoneshop.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.phoneshop.dto.CanhBaoTonKhoDTO;
import com.phoneshop.dto.DoanhThuTheoNgayDTO;
import com.phoneshop.dto.SanPhamBanChayDTO;
import com.phoneshop.dto.ThongKeTrangThaiDonHangDTO;
import com.phoneshop.entity.DonHang;

/**
 * Repository chuyên truy vấn dữ liệu thống kê Dashboard.
 */
public interface DashboardRepository extends Repository<DonHang, Integer> {

	// ==================== DOANH THU ====================

	/**
	 * Tính tổng doanh thu của đơn hàng đã giao và đã thanh toán trong khoảng thời
	 * gian.
	 */
	@Query("""
			SELECT SUM(tt.soTien)
			FROM ThanhToan tt
			WHERE tt.trangThai = 'DA_THANH_TOAN'
			AND tt.donHang.trangThaiDonHang.maTrangThai = 5
			AND tt.ngayThanhToan >= :tuThoiDiem
			AND tt.ngayThanhToan < :denThoiDiem
			""")
	BigDecimal tinhTongDoanhThu(@Param("tuThoiDiem") LocalDateTime tuThoiDiem,
			@Param("denThoiDiem") LocalDateTime denThoiDiem);

	/**
	 * Thống kê doanh thu theo ngày thanh toán.
	 */
	@Query("""
			SELECT new com.phoneshop.dto.DoanhThuTheoNgayDTO(
			    CAST(tt.ngayThanhToan AS LocalDate),
			    SUM(tt.soTien),
			    COUNT(tt.maTT)
			)
			FROM ThanhToan tt
			WHERE tt.trangThai = 'DA_THANH_TOAN'
			AND tt.donHang.trangThaiDonHang.maTrangThai = 5
			AND tt.ngayThanhToan >= :tuThoiDiem
			AND tt.ngayThanhToan < :denThoiDiem
			GROUP BY CAST(tt.ngayThanhToan AS LocalDate)
			ORDER BY CAST(tt.ngayThanhToan AS LocalDate) ASC
			""")
	List<DoanhThuTheoNgayDTO> thongKeDoanhThuTheoNgay(@Param("tuThoiDiem") LocalDateTime tuThoiDiem,
			@Param("denThoiDiem") LocalDateTime denThoiDiem);

	// ==================== ĐƠN HÀNG ====================

	/**
	 * Thống kê số lượng đơn hàng theo từng trạng thái.
	 *
	 * LEFT JOIN giúp hiển thị cả trạng thái chưa có đơn hàng.
	 */
	@Query("""
			SELECT new com.phoneshop.dto.ThongKeTrangThaiDonHangDTO(
			    tt.maTrangThai,
			    tt.tenTrangThai,
			    COUNT(dh.maDH)
			)
			FROM TrangThaiDonHang tt
			LEFT JOIN DonHang dh
			    ON dh.trangThaiDonHang = tt
			    AND dh.ngayDat >= :tuThoiDiem
			    AND dh.ngayDat < :denThoiDiem
			GROUP BY tt.maTrangThai, tt.tenTrangThai
			ORDER BY tt.maTrangThai ASC
			""")
	List<ThongKeTrangThaiDonHangDTO> thongKeTrangThaiDonHang(@Param("tuThoiDiem") LocalDateTime tuThoiDiem,
			@Param("denThoiDiem") LocalDateTime denThoiDiem);

	// ==================== KHÁCH HÀNG ====================

	/**
	 * Đếm tổng số khách hàng.
	 */
	@Query("""
			SELECT COUNT(kh.maKH)
			FROM KhachHang kh
			WHERE kh.vaiTro.tenVaiTro = 'CUSTOMER'
			""")
	Long demTongKhachHang();

	/**
	 * Đếm số khách hàng đang hoạt động.
	 */
	@Query("""
			SELECT COUNT(kh.maKH)
			FROM KhachHang kh
			WHERE kh.vaiTro.tenVaiTro = 'CUSTOMER'
			AND kh.trangThai = true
			""")
	Long demKhachHangHoatDong();

	// ==================== SẢN PHẨM ====================

	/**
	 * Đếm tổng số sản phẩm.
	 */
	@Query("""
			SELECT COUNT(sp.maSP)
			FROM SanPham sp
			""")
	Long demTongSanPham();

	/**
	 * Đếm số sản phẩm đang hoạt động.
	 */
	@Query("""
			SELECT COUNT(sp.maSP)
			FROM SanPham sp
			WHERE sp.trangThai = true
			""")
	Long demSanPhamHoatDong();

	/**
	 * Đếm tổng số phiên bản sản phẩm.
	 */
	@Query("""
			SELECT COUNT(pb.maPB)
			FROM PhienBan pb
			""")
	Long demTongPhienBan();

	// ==================== SẢN PHẨM BÁN CHẠY ====================

	/**
	 * Thống kê sản phẩm bán chạy.
	 *
	 * Gộp toàn bộ phiên bản thuộc cùng một sản phẩm. Chỉ tính đơn đã giao và đã
	 * thanh toán.
	 */
	@Query("""
			SELECT new com.phoneshop.dto.SanPhamBanChayDTO(
			    sp.maSP,
			    sp.tenSP,
			    SUM(ct.soLuong),
			    SUM(ct.thanhTien)
			)
			FROM ChiTietDonHang ct
			JOIN ct.phienBan pb
			JOIN pb.sanPham sp
			JOIN ThanhToan tt
			    ON tt.donHang = ct.donHang
			WHERE ct.donHang.trangThaiDonHang.maTrangThai = 5
			AND tt.trangThai = 'DA_THANH_TOAN'
			AND tt.ngayThanhToan >= :tuThoiDiem
			AND tt.ngayThanhToan < :denThoiDiem
			GROUP BY sp.maSP, sp.tenSP
			ORDER BY SUM(ct.soLuong) DESC, sp.maSP ASC
			""")
	List<SanPhamBanChayDTO> timSanPhamBanChay(@Param("tuThoiDiem") LocalDateTime tuThoiDiem,
			@Param("denThoiDiem") LocalDateTime denThoiDiem, Pageable pageable);

	// ==================== TỒN KHO ====================

	/**
	 * Tính tổng số lượng tồn tại tất cả các kho.
	 */
	@Query("""
			SELECT COALESCE(SUM(tk.soLuongTon), 0L)
			FROM TonKho tk
			""")
	Long tinhTongTonKho();

	/**
	 * Đếm phiên bản có tồn kho thấp.
	 *
	 * Chỉ tính phiên bản thuộc sản phẩm đang hoạt động. Phiên bản chưa có bản ghi
	 * tồn kho được tính là 0.
	 */
	@Query("""
			SELECT COUNT(pb.maPB)
			FROM PhienBan pb
			WHERE pb.sanPham.trangThai = true
			AND (
			    SELECT COALESCE(SUM(tk.soLuongTon), 0L)
			    FROM TonKho tk
			    WHERE tk.phienBan = pb
			) <= :nguongTonThap
			""")
	Long demPhienBanTonThap(@Param("nguongTonThap") Long nguongTonThap);

	/**
	 * Lấy danh sách phiên bản sắp hết hàng hoặc đã hết hàng.
	 */
	@Query("""
			SELECT new com.phoneshop.dto.CanhBaoTonKhoDTO(
			    pb.maPB,
			    sp.maSP,
			    sp.tenSP,
			    pb.sku,
			    COALESCE(SUM(tk.soLuongTon), 0L),
			    CASE
			        WHEN COALESCE(SUM(tk.soLuongTon), 0L) <= 0
			        THEN 'HET_HANG'
			        ELSE 'SAP_HET_HANG'
			    END
			)
			FROM PhienBan pb
			JOIN pb.sanPham sp
			LEFT JOIN TonKho tk
			    ON tk.phienBan = pb
			WHERE sp.trangThai = true
			GROUP BY pb.maPB, sp.maSP, sp.tenSP, pb.sku
			HAVING COALESCE(SUM(tk.soLuongTon), 0L)
			    <= :nguongTonThap
			ORDER BY COALESCE(SUM(tk.soLuongTon), 0L) ASC,
			    pb.maPB ASC
			""")
	List<CanhBaoTonKhoDTO> layDanhSachCanhBaoTonKho(@Param("nguongTonThap") Long nguongTonThap, Pageable pageable);

}