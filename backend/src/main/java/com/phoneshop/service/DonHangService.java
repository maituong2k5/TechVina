package com.phoneshop.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.dto.ChiTietDatHangRequestDTO;
import com.phoneshop.dto.ChiTietDonHangResponseDTO;
import com.phoneshop.dto.DatHangRequestDTO;
import com.phoneshop.dto.DatHangResponseDTO;
import com.phoneshop.dto.DonHangDetailDTO;
import com.phoneshop.dto.DonHangSummaryDTO;

import com.phoneshop.entity.ChiTietDonHang;
import com.phoneshop.entity.DonHang;
import com.phoneshop.entity.KhachHang;
import com.phoneshop.entity.PhanBoTonKho;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.entity.ThanhToan;
import com.phoneshop.entity.TonKho;
import com.phoneshop.entity.TrangThaiDonHang;

import com.phoneshop.repository.ChiTietDonHangRepository;
import com.phoneshop.repository.DonHangRepository;
import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.AnhRepository;
import com.phoneshop.repository.PhanBoTonKhoRepository;
import com.phoneshop.repository.PhienBanRepository;
import com.phoneshop.repository.ThanhToanRepository;
import com.phoneshop.repository.TonKhoRepository;
import com.phoneshop.repository.TrangThaiDonHangRepository;

/**
 * Service xử lý nghiệp vụ đặt hàng,
 * phân bổ tồn kho và thanh toán COD.
 */
@Service
public class DonHangService {
    private static String checkedText(String value, int limit) {
        if (value == null || value.isBlank()) return null;
        if (value.length() > limit) throw new IllegalArgumentException("Thông tin đơn hàng quá dài.");
        return value.strip();
    }


    private final KhachHangRepository khachHangRepository;
    private final PhienBanRepository phienBanRepository;
    private final TonKhoRepository tonKhoRepository;
    private final DonHangRepository donHangRepository;
    private final ChiTietDonHangRepository chiTietDonHangRepository;
    private final ThanhToanRepository thanhToanRepository;
    private final TrangThaiDonHangRepository trangThaiDonHangRepository;
    private final GiaBanService giaBanService;
    private final MaGiamDonService coupons;
    private final OnlinePaymentService payments;
    private final AnhRepository images;
    private final PhanBoTonKhoRepository phanBoTonKhoRepository;

    // Constructor injection.
    public DonHangService(
            KhachHangRepository khachHangRepository,
            PhienBanRepository phienBanRepository,
            TonKhoRepository tonKhoRepository,
            DonHangRepository donHangRepository,
            ChiTietDonHangRepository chiTietDonHangRepository,
            ThanhToanRepository thanhToanRepository,
            TrangThaiDonHangRepository trangThaiDonHangRepository,
            GiaBanService giaBanService,
            MaGiamDonService coupons,
            OnlinePaymentService payments,
            AnhRepository images,
            PhanBoTonKhoRepository phanBoTonKhoRepository) {

        this.khachHangRepository = khachHangRepository;
        this.phienBanRepository = phienBanRepository;
        this.tonKhoRepository = tonKhoRepository;
        this.donHangRepository = donHangRepository;
        this.chiTietDonHangRepository = chiTietDonHangRepository;
        this.thanhToanRepository = thanhToanRepository;
        this.trangThaiDonHangRepository = trangThaiDonHangRepository;
        this.giaBanService = giaBanService;
        this.coupons = coupons;
        this.payments = payments;
        this.images = images;
        this.phanBoTonKhoRepository = phanBoTonKhoRepository;
    }

    // ==================== ĐẶT HÀNG ====================

    @Transactional
    public DatHangResponseDTO datHang(
            DatHangRequestDTO request,
            String cognitoSub) {

        // Kiểm tra dữ liệu đầu vào.
        kiemTraDuLieuDatHang(request);

        KhachHang khachHang =
                layKhachHangHienTai(cognitoSub);

        BigDecimal tongTien = BigDecimal.ZERO;

        // Lưu giá bán của từng phiên bản.
        Map<Integer, BigDecimal> bangGiaDatHang =
                new HashMap<>();

        // Lưu phân bổ tồn kho của từng phiên bản.
        Map<Integer, List<PhanBoTonKho>> bangPhanBoTonKho =
                new HashMap<>();

        List<ChiTietDatHangRequestDTO> danhSachSanPham =
                new ArrayList<>(request.getDanhSachSanPham());

        // Sắp xếp để khóa tồn kho nhất quán.
        danhSachSanPham.sort(
                Comparator.comparing(
                        ChiTietDatHangRequestDTO::getMaPB));

        for (ChiTietDatHangRequestDTO item : danhSachSanPham) {

            PhienBan phienBan = layPhienBan(item.getMaPB());

            // Khóa và kiểm tra tồn kho.
            List<TonKho> danhSachTonKho =
                    khoaVaKiemTraTonKho(
                            item.getMaPB(),
                            item.getSoLuong());

            // Kiểm tra trạng thái kinh doanh của sản phẩm.
            if (phienBan.getSanPham() == null
                    || !Boolean.TRUE.equals(
                            phienBan.getSanPham().getTrangThai())) {

                throw new IllegalArgumentException(
                        "Sản phẩm đã ngừng kinh doanh: "
                                + item.getMaPB());
            }

            // Lấy giá gốc tại Backend.
            BigDecimal giaGoc =
                    giaBanService.layGiaGoc(item.getMaPB());

            if (giaGoc == null
                    || giaGoc.compareTo(BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException(
                        "Phiên bản sản phẩm chưa có giá bán hợp lệ: "
                                + item.getMaPB());
            }

            // Tính giá sau khuyến mãi tại Backend.
            BigDecimal giaSauGiam =
                    giaBanService.tinhGiaSauGiam(
                            item.getMaPB(),
                            giaGoc,
                            LocalDateTime.now());

            if (giaSauGiam == null
                    || giaSauGiam.compareTo(BigDecimal.ZERO) <= 0
                    || giaSauGiam.compareTo(giaGoc) > 0) {

                throw new IllegalStateException(
                        "Giá bán sau khuyến mãi không hợp lệ. "
                                + "Phiên bản: " + item.getMaPB());
            }

            bangGiaDatHang.put(
                    item.getMaPB(),
                    giaSauGiam);

            // Tính thành tiền.
            BigDecimal thanhTien = giaSauGiam.multiply(
                    BigDecimal.valueOf(item.getSoLuong()));

            if (thanhTien.compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalStateException(
                        "Thành tiền sản phẩm không hợp lệ");
            }

            tongTien = tongTien.add(thanhTien);

            // Trừ tồn kho và ghi nhận số lượng lấy từ từng kho.
            List<PhanBoTonKho> danhSachPhanBo =
                    truTonKho(
                            danhSachTonKho,
                            item.getSoLuong());

            bangPhanBoTonKho.put(
                    item.getMaPB(),
                    danhSachPhanBo);
        }

        var discount = coupons.calculate(request.getMaUuDai(), tongTien);
        if (discount.error() != null) throw new IllegalArgumentException(discount.error());
        tongTien = tongTien.subtract(discount.amount());
        if (request.getTongDuKien() != null && tongTien.compareTo(request.getTongDuKien()) != 0)
            throw new IllegalArgumentException("Tổng tiền đã thay đổi. Vui lòng kiểm tra lại giỏ hàng.");

        if (tongTien.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Tổng tiền đơn hàng phải lớn hơn 0");
        }

        // Tạo và lưu đơn hàng.
        DonHang donHang =
                taoDonHang(request, khachHang, tongTien);

        donHang = donHangRepository.saveAndFlush(donHang);
        coupons.save(donHang.getMaDH(), discount);

        // Lưu chi tiết đơn hàng và phân bổ tồn kho.
        for (ChiTietDatHangRequestDTO item : danhSachSanPham) {

            BigDecimal donGia =
                    bangGiaDatHang.get(item.getMaPB());

            if (donGia == null) {

                throw new IllegalStateException(
                        "Không tìm thấy giá đặt hàng của phiên bản: "
                                + item.getMaPB());
            }

            PhienBan phienBan =
                    layPhienBan(item.getMaPB());

            // Lưu chi tiết đơn hàng.
            ChiTietDonHang chiTiet =
                    luuChiTietDonHang(
                            donHang,
                            phienBan,
                            item.getSoLuong(),
                            donGia);

            // Lấy phân bổ đã ghi nhận khi trừ tồn.
            List<PhanBoTonKho> danhSachPhanBo =
                    bangPhanBoTonKho.get(item.getMaPB());

            if (danhSachPhanBo == null
                    || danhSachPhanBo.isEmpty()) {

                throw new IllegalStateException(
                        "Không tìm thấy phân bổ tồn kho của phiên bản: "
                                + item.getMaPB());
            }

            // Kiểm tra tổng số lượng phân bổ.
            int tongSoLuongPhanBo = danhSachPhanBo.stream()
                    .mapToInt(PhanBoTonKho::getSoLuong)
                    .sum();

            if (tongSoLuongPhanBo != item.getSoLuong()) {

                throw new IllegalStateException(
                        "Số lượng phân bổ tồn kho không hợp lệ");
            }

            // Liên kết với chi tiết đơn hàng.
            for (PhanBoTonKho phanBo : danhSachPhanBo) {

                phanBo.setChiTietDonHang(chiTiet);
            }

            // Lưu toàn bộ phân bổ.
            phanBoTonKhoRepository.saveAll(danhSachPhanBo);
        }

        String method = request.getPhuongThucThanhToan();
        payments.register(donHang.getMaDH(),method,tongTien);
        luuThanhToan(donHang, tongTien,method);

        return new DatHangResponseDTO(
                donHang.getMaDH(),
                donHang.getTongTien(),
                donHang.getTrangThaiDonHang().getTenTrangThai(),
                method,
                "CHUA_THANH_TOAN",
                donHang.getNgayDat());
    }

    // ==================== DANH SÁCH ĐƠN HÀNG ====================

    @Transactional(readOnly = true)
    public List<DonHangSummaryDTO> layDanhSachDonHang(
            String cognitoSub) {

        KhachHang khachHang =
                layKhachHangHienTai(cognitoSub);

        List<DonHang> danhSachDonHang =
                donHangRepository
                        .findByKhachHang_MaKHOrderByNgayDatDescMaDHDesc(
                                khachHang.getMaKH());

        // Chỉ truyền mã đơn của khách đã xác thực. Cả danh sách dùng chung hai truy vấn
        // lấy dòng sản phẩm và ảnh, thay vì gọi lại cho từng đơn và từng phiên bản.
        var items = orderItems(danhSachDonHang.stream().map(DonHang::getMaDH).toList());
        return danhSachDonHang.stream()
                .map(donHang -> {
                    var summary = new DonHangSummaryDTO(
                        donHang.getMaDH(),
                        donHang.getTrangThaiDonHang()
                                .getTenTrangThai(),
                        donHang.getTongTien(),
                        donHang.getNgayDat());
                    summary.setDanhSachSanPham(items.getOrDefault(donHang.getMaDH(), List.of()));
                    return summary;
                })
                .toList();
    }

    // ==================== CHI TIẾT ĐƠN HÀNG ====================

    @Transactional(readOnly = true)
    public DonHangDetailDTO layChiTietDonHang(
            Integer maDH,
            String cognitoSub) {

        KhachHang khachHang =
                layKhachHangHienTai(cognitoSub);

        DonHang donHang = donHangRepository.findById(maDH)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy đơn hàng"));

        // Kiểm tra quyền sở hữu đơn hàng.
        if (!donHang.getKhachHang().getMaKH()
                .equals(khachHang.getMaKH())) {

            throw new AccessDeniedException(
                    "Bạn không có quyền xem đơn hàng này");
        }

        var danhSachSanPham = orderItems(List.of(maDH)).getOrDefault(maDH, List.of());

        return new DonHangDetailDTO(
                donHang.getMaDH(),
                donHang.getTrangThaiDonHang().getTenTrangThai(),
                donHang.getNgayDat(),
                donHang.getHoTenNguoiNhan(),
                donHang.getEmailNhanHang(),
                donHang.getSoDienThoaiNguoiNhan(),
                donHang.getTinhThanh(),
                donHang.getQuanHuyen(),
                donHang.getPhuongXa(),
                donHang.getDiaChiChiTiet(),
                donHang.getTongTien(),
                danhSachSanPham);
    }

    // ==================== KIỂM TRA DỮ LIỆU ====================

    private void kiemTraDuLieuDatHang(
            DatHangRequestDTO request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Thông tin đặt hàng không được để trống");
        }

        if (request.getHoTenNguoiNhan() == null
                || request.getHoTenNguoiNhan().isBlank()) {

            throw new IllegalArgumentException(
                    "Vui lòng nhập họ tên người nhận");
        }

        if (request.getSoDienThoaiNguoiNhan() == null
                || !request.getSoDienThoaiNguoiNhan()
                        .matches("^0[0-9]{9}$")) {

            throw new IllegalArgumentException(
                    "Số điện thoại người nhận không hợp lệ");
        }

        String loaiDiaChi = request.getLoaiDiaChi();

        if (!"NEW".equals(loaiDiaChi)
                && !"OLD".equals(loaiDiaChi)) {

            throw new IllegalArgumentException(
                    "Loại địa chỉ giao hàng không hợp lệ");
        }

        if (request.getTinhThanh() == null
                || request.getTinhThanh().isBlank()
                || request.getPhuongXa() == null
                || request.getPhuongXa().isBlank()
                || request.getDiaChiChiTiet() == null
                || request.getDiaChiChiTiet().isBlank()) {

            throw new IllegalArgumentException(
                    "Vui lòng nhập đầy đủ địa chỉ giao hàng");
        }

        if ("OLD".equals(loaiDiaChi)
                && (request.getQuanHuyen() == null
                        || request.getQuanHuyen().isBlank())) {

            throw new IllegalArgumentException(
                    "Vui lòng chọn Quận/Huyện "
                            + "đối với địa chỉ trước sáp nhập");
        }

        if (request.getHoTenNguoiNhan().trim().length() > 100
                || request.getTinhThanh().trim().length() > 100
                || (request.getQuanHuyen() != null
                        && request.getQuanHuyen().trim().length() > 100)
                || request.getPhuongXa().trim().length() > 100
                || request.getDiaChiChiTiet().trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Thông tin người nhận hoặc địa chỉ "
                            + "vượt quá độ dài cho phép");
        }

        if (request.getDanhSachSanPham() == null
                || request.getDanhSachSanPham().isEmpty()) {

            throw new IllegalArgumentException(
                    "Đơn hàng phải có ít nhất một sản phẩm");
        }

        Set<Integer> danhSachMaPB = new HashSet<>();

        for (ChiTietDatHangRequestDTO item :
                request.getDanhSachSanPham()) {

            if (item == null
                    || item.getMaPB() == null
                    || item.getSoLuong() == null
                    || item.getSoLuong() <= 0) {

                throw new IllegalArgumentException(
                        "Thông tin phiên bản hoặc số lượng không hợp lệ");
            }

            if (!danhSachMaPB.add(item.getMaPB())) {

                throw new IllegalArgumentException(
                        "Phiên bản sản phẩm bị trùng trong đơn hàng: "
                                + item.getMaPB());
            }
        }
    }

    // ==================== XÁC ĐỊNH KHÁCH HÀNG ====================

    private KhachHang layKhachHangHienTai(
            String cognitoSub) {

        if (cognitoSub == null || cognitoSub.isBlank()) {

            throw new AccessDeniedException(
                    "Không xác định được danh tính khách hàng");
        }

        return khachHangRepository
                .findByCognitoSubAndTrangThai(cognitoSub, true)
                .orElseThrow(() -> new AccessDeniedException(
                        "Tài khoản khách hàng chưa được liên kết "
                                + "hoặc đã bị khóa"));
    }

    // ==================== TÌM PHIÊN BẢN ====================

    private PhienBan layPhienBan(Integer maPB) {

        if (maPB == null || maPB <= 0) {

            throw new IllegalArgumentException(
                    "Mã phiên bản sản phẩm không hợp lệ");
        }

        return phienBanRepository.findById(maPB)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy phiên bản sản phẩm: " + maPB));
    }

    // ==================== KIỂM TRA TỒN KHO ====================

    private List<TonKho> khoaVaKiemTraTonKho(
            Integer maPB,
            Integer soLuongDat) {

        if (maPB == null
                || soLuongDat == null
                || soLuongDat <= 0) {

            throw new IllegalArgumentException(
                    "Thông tin kiểm tra tồn kho không hợp lệ");
        }

        List<TonKho> danhSachTonKho =
                tonKhoRepository.findByMaPBForUpdate(maPB);

        long tongSoLuongTon = 0;

        for (TonKho tonKho : danhSachTonKho) {

            Integer soLuongTon = tonKho.getSoLuongTon();

            if (soLuongTon == null || soLuongTon < 0) {

                throw new IllegalStateException(
                        "Dữ liệu tồn kho không hợp lệ: " + maPB);
            }

            tongSoLuongTon += soLuongTon;
        }

        if (tongSoLuongTon < soLuongDat) {

            throw new IllegalArgumentException(
                    "Không đủ tồn kho cho phiên bản: "
                            + maPB
                            + ". Còn lại: " + tongSoLuongTon);
        }

        return danhSachTonKho;
    }

    // ==================== TRỪ VÀ PHÂN BỔ TỒN KHO ====================

    private List<PhanBoTonKho> truTonKho(
            List<TonKho> danhSachTonKho,
            Integer soLuongDat) {

        if (danhSachTonKho == null
                || soLuongDat == null
                || soLuongDat <= 0) {

            throw new IllegalArgumentException(
                    "Thông tin trừ tồn kho không hợp lệ");
        }

        List<PhanBoTonKho> danhSachPhanBo =
                new ArrayList<>();

        int soLuongConPhaiTru = soLuongDat;

        for (TonKho tonKho : danhSachTonKho) {

            if (soLuongConPhaiTru == 0) {
                break;
            }

            int soLuongHienTai =
                    tonKho.getSoLuongTon();

            int soLuongTru = Math.min(
                    soLuongHienTai,
                    soLuongConPhaiTru);

            // Bỏ qua kho không còn sản phẩm.
            if (soLuongTru <= 0) {
                continue;
            }

            // Trừ tồn kho.
            tonKho.setSoLuongTon(
                    soLuongHienTai - soLuongTru);

            tonKhoRepository.save(tonKho);

            // Ghi nhận lượng hàng đã lấy từ kho.
            PhanBoTonKho phanBo =
                    new PhanBoTonKho();

            phanBo.setTonKho(tonKho);
            phanBo.setSoLuong(soLuongTru);

            danhSachPhanBo.add(phanBo);

            soLuongConPhaiTru -= soLuongTru;
        }

        if (soLuongConPhaiTru > 0) {

            throw new IllegalStateException(
                    "Không thể trừ đủ số lượng tồn kho");
        }

        return danhSachPhanBo;
    }

    // ==================== TẠO ĐƠN HÀNG ====================

    private DonHang taoDonHang(
            DatHangRequestDTO request,
            KhachHang khachHang,
            BigDecimal tongTien) {

        TrangThaiDonHang trangThai =
                trangThaiDonHangRepository
                        .findByTenTrangThai("Chờ xác nhận")
                        .orElseThrow(() -> new IllegalStateException(
                                "Không tìm thấy trạng thái Chờ xác nhận"));

        DonHang donHang = new DonHang();

        donHang.setKhachHang(khachHang);
        donHang.setTrangThaiDonHang(trangThai);

        donHang.setHoTenNguoiNhan(
                request.getHoTenNguoiNhan().trim());

        donHang.setSoDienThoaiNguoiNhan(
                request.getSoDienThoaiNguoiNhan().trim());

        donHang.setTinhThanh(
                request.getTinhThanh().trim());

        donHang.setQuanHuyen(
                "OLD".equals(request.getLoaiDiaChi())
                        ? request.getQuanHuyen().trim()
                        : null);

        donHang.setPhuongXa(
                request.getPhuongXa().trim());

        donHang.setDiaChiChiTiet(
                request.getDiaChiChiTiet().trim());

        donHang.setEmailNhanHang(checkedText(request.getEmailNhanHang(), 254));
        donHang.setGhiChu(checkedText(request.getGhiChu(), 500));
        donHang.setTenHoaDon(checkedText(request.getTenHoaDon(), 150));
        donHang.setMaSoThue(checkedText(request.getMaSoThue(), 30));
        donHang.setDiaChiHoaDon(checkedText(request.getDiaChiHoaDon(), 255));
        donHang.setTongTien(tongTien);
        donHang.setNgayDat(LocalDateTime.now());

        return donHang;
    }

    // ==================== LƯU CHI TIẾT ====================

    private ChiTietDonHang luuChiTietDonHang(
            DonHang donHang,
            PhienBan phienBan,
            Integer soLuong,
            BigDecimal donGia) {

        if (donHang == null
                || donHang.getMaDH() == null
                || phienBan == null
                || soLuong == null
                || soLuong <= 0
                || donGia == null
                || donGia.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Thông tin chi tiết đơn hàng không hợp lệ");
        }

        ChiTietDonHang chiTiet =
                new ChiTietDonHang();

        chiTiet.setDonHang(donHang);
        chiTiet.setPhienBan(phienBan);
        chiTiet.setSoLuong(soLuong);
        chiTiet.setDonGia(donGia);

        chiTiet.setThanhTien(
                donGia.multiply(BigDecimal.valueOf(soLuong)));

        return chiTietDonHangRepository.save(chiTiet);
    }

    // ==================== THANH TOÁN COD ====================

    private void luuThanhToan(
            DonHang donHang,
            BigDecimal tongTien, String method) {

        if (donHang == null
                || donHang.getMaDH() == null
                || tongTien == null
                || tongTien.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Thông tin thanh toán COD không hợp lệ");
        }

        ThanhToan thanhToan =
                new ThanhToan();

        thanhToan.setDonHang(donHang);
        thanhToan.setPhuongThuc(method);
        thanhToan.setSoTien(tongTien);
        thanhToan.setTrangThai("CHUA_THANH_TOAN");
        thanhToan.setNgayThanhToan(null);

        thanhToanRepository.save(thanhToan);
    }

    private Map<Integer, List<ChiTietDonHangResponseDTO>> orderItems(List<Integer> ids) {
        if (ids.isEmpty()) return Map.of();
        var lines = chiTietDonHangRepository.findByDonHang_MaDHInOrderByMaCTDHAsc(ids);
        if (lines.isEmpty()) return Map.of();

        var variants = lines.stream().map(line -> line.getPhienBan().getMaPB()).distinct().toList();
        Map<Integer, String> covers = new HashMap<>();
        for (var cover : images.findCovers(variants)) {
            covers.put(cover.getVariantId(), cover.getUrl());
        }

        Map<Integer, List<ChiTietDonHangResponseDTO>> result = new HashMap<>();
        for (var line : lines) {
            var variant = line.getPhienBan();
            var product = variant.getSanPham();
            var config = variant.getCauHinhDungLuong();
            // Dùng giá đã chốt trên đơn, kể cả khi giá niêm yết hiện tại thay đổi.
            var item = new ChiTietDonHangResponseDTO(
                variant.getMaPB(), product.getTenSP(), line.getSoLuong(),
                line.getDonGia(), line.getThanhTien(), covers.get(variant.getMaPB()),
                variant.getMauSac().getTenMau(),
                config == null || config.getRom() == null ? null : config.getRom().getDungLuong(),
                product.getDanhMuc().getTenDanhMuc());
            item.setMaSP(product.getMaSP());
            result.computeIfAbsent(line.getDonHang().getMaDH(), key -> new ArrayList<>()).add(item);
        }
        return result;
    }
}
