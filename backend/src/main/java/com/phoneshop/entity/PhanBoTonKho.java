package com.phoneshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Entity quản lý phân bổ tồn kho của chi tiết đơn hàng.
 */
@Entity
@Table(
        name = "phanbotonkho",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UQ_PhanBo_ChiTiet_TonKho",
                        columnNames = {
                                "MaCTDH",
                                "MaTonKho"
                        }
                )
        }
)
public class PhanBoTonKho {

    // Khóa chính của bản ghi phân bổ.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MaPhanBo")
    private Integer maPhanBo;

    // Chi tiết đơn hàng được phân bổ.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaCTDH", nullable = false)
    private ChiTietDonHang chiTietDonHang;

    // Bản ghi tồn kho đã bị trừ.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTonKho", nullable = false)
    private TonKho tonKho;

    // Số lượng sản phẩm đã lấy từ kho.
    @Column(name = "SoLuong", nullable = false)
    private Integer soLuong;

    public PhanBoTonKho() {
    }

    public Integer getMaPhanBo() {
        return maPhanBo;
    }

    public void setMaPhanBo(Integer maPhanBo) {
        this.maPhanBo = maPhanBo;
    }

    public ChiTietDonHang getChiTietDonHang() {
        return chiTietDonHang;
    }

    public void setChiTietDonHang(
            ChiTietDonHang chiTietDonHang) {

        this.chiTietDonHang = chiTietDonHang;
    }

    public TonKho getTonKho() {
        return tonKho;
    }

    public void setTonKho(TonKho tonKho) {
        this.tonKho = tonKho;
    }

    public Integer getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(Integer soLuong) {
        this.soLuong = soLuong;
    }
}