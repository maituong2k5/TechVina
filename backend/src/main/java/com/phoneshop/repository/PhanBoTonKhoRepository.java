package com.phoneshop.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phoneshop.entity.PhanBoTonKho;

@Repository
public interface PhanBoTonKhoRepository
        extends JpaRepository<PhanBoTonKho, Integer> {

    // Lấy danh sách phân bổ theo chi tiết đơn hàng
    List<PhanBoTonKho> findByChiTietDonHang_MaCTDH(
            Integer maCTDH);

    // Lấy danh sách phân bổ theo đơn hàng
    List<PhanBoTonKho> findByChiTietDonHang_DonHang_MaDH(
            Integer maDH);

    // Projection chứa thông tin cần thiết để hoàn tồn kho
    public interface ThongTinPhanBo {

        Integer getMaCTDH();

        Integer getMaTonKho();

        Integer getSoLuong();
    }

    // Lấy thông tin phân bổ tồn kho của đơn hàng
    @Query("""
            SELECT pb.chiTietDonHang.maCTDH AS maCTDH,
                   pb.tonKho.maTonKho AS maTonKho,
                   pb.soLuong AS soLuong
            FROM PhanBoTonKho pb
            WHERE pb.chiTietDonHang.donHang.maDH = :maDH
            ORDER BY pb.chiTietDonHang.maCTDH ASC,
                     pb.tonKho.maTonKho ASC
            """)
    List<ThongTinPhanBo> timDuLieuHoanKho(
            @Param("maDH") Integer maDH);
}