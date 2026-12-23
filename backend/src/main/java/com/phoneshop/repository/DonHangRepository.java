package com.phoneshop.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.DonHang;

import jakarta.persistence.LockModeType;

@Repository
public interface DonHangRepository
        extends JpaRepository<DonHang, Integer> {

    @org.springframework.data.jpa.repository.Modifying
    @Query(value = "INSERT INTO lichsudonhang(MaDH,MaTrangThai,ThoiGian) VALUES (?1,?2,CURRENT_TIMESTAMP(3)) ON DUPLICATE KEY UPDATE ThoiGian=CURRENT_TIMESTAMP(3)", nativeQuery = true)
    void recordStatus(Integer orderId, Integer status);

    // ================= CUSTOMER =================

    List<DonHang> findByKhachHang_MaKHOrderByNgayDatDescMaDHDesc(
            Integer maKH);

    // ================= ADMIN / STAFF =================

    List<DonHang> findAllByOrderByNgayDatDescMaDHDesc();

    @Query("""
            SELECT dh
            FROM DonHang dh
            WHERE (
                :keyword IS NULL
                OR LOWER(dh.hoTenNguoiNhan)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR dh.soDienThoaiNguoiNhan
                    LIKE CONCAT('%', :keyword, '%')
            )
            AND (:maDH IS NULL OR dh.maDH = :maDH)
            AND (
                :maTrangThai IS NULL
                OR dh.trangThaiDonHang.maTrangThai = :maTrangThai
            )
            AND (:maKH IS NULL OR dh.khachHang.maKH = :maKH)
            AND (:tuNgay IS NULL OR dh.ngayDat >= :tuNgay)
            AND (:denNgay IS NULL OR dh.ngayDat < :denNgay)
            """)
    Page<DonHang> timKiemDonHangQuanLy(
            @Param("keyword") String keyword,
            @Param("maDH") Integer maDH,
            @Param("maTrangThai") Integer maTrangThai,
            @Param("maKH") Integer maKH,
            @Param("tuNgay") LocalDateTime tuNgay,
            @Param("denNgay") LocalDateTime denNgay,
            Pageable pageable);

    @Query("""
            SELECT dh
            FROM DonHang dh
            WHERE (
                :maTrangThai IS NULL
                OR dh.trangThaiDonHang.maTrangThai = :maTrangThai
            )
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
    Page<DonHang> timKiemDonHang(
            @Param("keyword") String keyword,
            @Param("maTrangThai") Integer maTrangThai,
            Pageable pageable);

    // Khóa đơn hàng khi cập nhật.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT dh
            FROM DonHang dh
            WHERE dh.maDH = :maDH
            """)
    Optional<DonHang> findByMaDHForUpdate(
            @Param("maDH") Integer maDH);

    // Đếm đơn hàng theo trạng thái.
    long countByTrangThaiDonHang_MaTrangThai(
            Integer maTrangThai);

    // Thống kê đơn hàng theo trạng thái.
    @Query("""
            SELECT dh.trangThaiDonHang.maTrangThai, COUNT(dh)
            FROM DonHang dh
            GROUP BY dh.trangThaiDonHang.maTrangThai
            """)
    List<Object[]> thongKeTheoTrangThai();
}