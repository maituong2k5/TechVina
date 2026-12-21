package com.phoneshop.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.entity.ChiTietDonHang;
import com.phoneshop.entity.TonKho;
import com.phoneshop.repository.ChiTietDonHangRepository;
import com.phoneshop.repository.PhanBoTonKhoRepository;
import com.phoneshop.repository.PhanBoTonKhoRepository.ThongTinPhanBo;
import com.phoneshop.repository.TonKhoRepository;

/**
 * Service xử lý hoàn tồn kho khi hủy đơn hàng.
 */
@Service
public class HoanTonKhoService {

    private final ChiTietDonHangRepository chiTietDonHangRepository;
    private final PhanBoTonKhoRepository phanBoTonKhoRepository;
    private final TonKhoRepository tonKhoRepository;

    /**
     * Constructor Injection.
     */
    public HoanTonKhoService(
            ChiTietDonHangRepository chiTietDonHangRepository,
            PhanBoTonKhoRepository phanBoTonKhoRepository,
            TonKhoRepository tonKhoRepository) {

        this.chiTietDonHangRepository = chiTietDonHangRepository;
        this.phanBoTonKhoRepository = phanBoTonKhoRepository;
        this.tonKhoRepository = tonKhoRepository;
    }

    /**
     * Hoàn tồn kho cho đơn hàng bị hủy.
     *
     * Phải được gọi trong transaction đã khóa đơn hàng
     * và kiểm tra điều kiện hủy.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void hoanTonKho(Integer maDH) {

        // Kiểm tra mã đơn hàng
        if (maDH == null || maDH <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mã đơn hàng không hợp lệ");
        }

        // Lấy danh sách chi tiết đơn hàng
        List<ChiTietDonHang> danhSachChiTiet =
                chiTietDonHangRepository
                .findByDonHang_MaDHOrderByMaCTDHAsc(maDH);

        if (danhSachChiTiet.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Đơn hàng không có sản phẩm để hoàn kho");
        }

        // Lấy thông tin phân bổ tồn kho
        List<ThongTinPhanBo> danhSachPhanBo =
                phanBoTonKhoRepository.timDuLieuHoanKho(maDH);

        if (danhSachPhanBo.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Đơn hàng chưa có dữ liệu phân bổ tồn kho");
        }

        // Lưu chi tiết đơn hàng theo mã chi tiết
        Map<Integer, ChiTietDonHang> chiTietMap =
                new HashMap<>();

        // Tổng số lượng đã phân bổ theo từng chi tiết
        Map<Integer, Long> tongPhanBo =
                new HashMap<>();

        // Nhóm số lượng cần hoàn theo mã phiên bản và mã tồn kho
        Map<Integer, Map<Integer, Long>> duLieuHoanKho =
                new TreeMap<>();

        for (ChiTietDonHang chiTiet : danhSachChiTiet) {

            if (chiTiet.getSoLuong() == null
                    || chiTiet.getSoLuong() <= 0
                    || chiTiet.getPhienBan() == null
                    || chiTiet.getPhienBan().getMaPB() == null) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Dữ liệu chi tiết đơn hàng không hợp lệ");
            }

            chiTietMap.put(
                    chiTiet.getMaCTDH(),
                    chiTiet);
        }

        // Kiểm tra và tổng hợp dữ liệu phân bổ
        for (ThongTinPhanBo phanBo : danhSachPhanBo) {

            Integer maCTDH = phanBo.getMaCTDH();
            Integer maTonKho = phanBo.getMaTonKho();
            Integer soLuong = phanBo.getSoLuong();

            ChiTietDonHang chiTiet = chiTietMap.get(maCTDH);

            if (chiTiet == null
                    || maTonKho == null
                    || soLuong == null
                    || soLuong <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Dữ liệu phân bổ tồn kho không hợp lệ");
            }

            Integer maPB = chiTiet.getPhienBan().getMaPB();

            // Cộng tổng số lượng phân bổ
            tongPhanBo.merge(
                    maCTDH,
                    soLuong.longValue(),
                    Long::sum);

            // Nhóm số lượng cần hoàn theo từng kho
            duLieuHoanKho
                    .computeIfAbsent(maPB, key -> new TreeMap<>())
                    .merge(
                            maTonKho,
                            soLuong.longValue(),
                            Long::sum);
        }

        // Kiểm tra số lượng phân bổ có khớp đơn hàng hay không
        for (ChiTietDonHang chiTiet : danhSachChiTiet) {

            long soLuongDaPhanBo = tongPhanBo.getOrDefault(
                    chiTiet.getMaCTDH(), 0L);

            if (soLuongDaPhanBo != chiTiet.getSoLuong().longValue()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Số lượng phân bổ không khớp với đơn hàng");
            }
        }

        // Thực hiện hoàn kho theo thứ tự mã phiên bản tăng dần
        for (Map.Entry<Integer, Map<Integer, Long>> entry
                : duLieuHoanKho.entrySet()) {

            Integer maPB = entry.getKey();

            Map<Integer, Long> danhSachCanHoan =
                    entry.getValue();

            // Khóa các bản ghi tồn kho của phiên bản
            List<TonKho> danhSachTonKho =
                    tonKhoRepository.findByMaPBForUpdate(maPB);

            Map<Integer, TonKho> tonKhoMap = new HashMap<>();

            for (TonKho tonKho : danhSachTonKho) {

                tonKhoMap.put(
                        tonKho.getMaTonKho(),
                        tonKho);
            }

            // Hoàn đúng kho đã xuất hàng
            for (Map.Entry<Integer, Long> kho
                    : danhSachCanHoan.entrySet()) {

                TonKho tonKho = tonKhoMap.get(kho.getKey());

                if (tonKho == null) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Không tìm thấy kho đã xuất sản phẩm");
                }

                if (tonKho.getSoLuongTon() == null
                        || tonKho.getSoLuongTon() < 0) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Số lượng tồn kho không hợp lệ");
                }

                long soLuongMoi =
                        tonKho.getSoLuongTon().longValue()
                        + kho.getValue();

                // Tránh vượt giới hạn kiểu Integer
                if (soLuongMoi > Integer.MAX_VALUE) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Số lượng tồn kho vượt giới hạn");
                }

                // Cộng lại số lượng sản phẩm
                tonKho.setSoLuongTon((int) soLuongMoi);
            }
        }

        // Đồng bộ thay đổi xuống database
        tonKhoRepository.flush();
    }
}