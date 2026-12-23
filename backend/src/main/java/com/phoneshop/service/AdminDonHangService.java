package com.phoneshop.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.AdminDonHangDetailDTO;
import com.phoneshop.dto.AdminDonHangSummaryDTO;
import com.phoneshop.dto.CapNhatThanhToanRequestDTO;
import com.phoneshop.dto.CapNhatTrangThaiDonHangRequestDTO;
import com.phoneshop.dto.ChiTietDonHangResponseDTO;
import com.phoneshop.dto.LookupResponseDTO;
import com.phoneshop.entity.DonHang;
import com.phoneshop.entity.ThanhToan;
import com.phoneshop.entity.TrangThaiDonHang;
import com.phoneshop.repository.ChiTietDonHangRepository;
import com.phoneshop.repository.DonHangRepository;
import com.phoneshop.repository.ThanhToanRepository;
import com.phoneshop.repository.TrangThaiDonHangRepository;

/**
 * Service quản lý đơn hàng dành cho Admin và Staff.
 */
@Service
@Transactional(readOnly = true)
public class AdminDonHangService {

    // Trạng thái đơn hàng
    private static final int CHO_XAC_NHAN = 1;
    private static final int DA_XAC_NHAN = 2;
    private static final int DANG_CHUAN_BI = 3;
    private static final int DANG_GIAO = 4;
    private static final int DA_GIAO = 5;
    private static final int DA_HUY = 6;

    // Trạng thái thanh toán
    private static final String CHUA_THANH_TOAN =
            "CHUA_THANH_TOAN";

    private static final String DA_THANH_TOAN =
            "DA_THANH_TOAN";

    private static final String COD = "COD";

    private final DonHangRepository donHangRepository;

    private final ChiTietDonHangRepository
            chiTietDonHangRepository;

    private final ThanhToanRepository thanhToanRepository;

    private final TrangThaiDonHangRepository
            trangThaiDonHangRepository;

    private final HoanTonKhoService hoanTonKhoService;

    /**
     * Constructor Injection.
     */
    public AdminDonHangService(
            DonHangRepository donHangRepository,
            ChiTietDonHangRepository chiTietDonHangRepository,
            ThanhToanRepository thanhToanRepository,
            TrangThaiDonHangRepository trangThaiDonHangRepository,
            HoanTonKhoService hoanTonKhoService) {

        this.donHangRepository = donHangRepository;
        this.chiTietDonHangRepository = chiTietDonHangRepository;
        this.thanhToanRepository = thanhToanRepository;
        this.trangThaiDonHangRepository = trangThaiDonHangRepository;
        this.hoanTonKhoService = hoanTonKhoService;
    }

    // ================= DANH SÁCH ĐƠN HÀNG =================

    /**
     * Tìm kiếm, lọc và phân trang đơn hàng.
     */
    public Page<AdminDonHangSummaryDTO> layDanhSachDonHang(
            String keyword,
            Integer maDH,
            Integer maTrangThai,
            Integer maKH,
            LocalDateTime tuNgay,
            LocalDateTime denNgay,
            int page,
            int size) {

        kiemTraPhanTrang(page, size);

        if (maDH != null) {
            kiemTraMaHopLe(maDH, "Mã đơn hàng");
        }

        if (maKH != null) {
            kiemTraMaHopLe(maKH, "Mã khách hàng");
        }

        if (maTrangThai != null) {

            kiemTraMaHopLe(maTrangThai, "Mã trạng thái");

            if (!trangThaiDonHangRepository.existsById(maTrangThai)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trạng thái đơn hàng không hợp lệ");
            }
        }

        if (tuNgay != null && denNgay != null
                && !tuNgay.isBefore(denNgay)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Từ ngày phải nhỏ hơn đến ngày");
        }

        if (keyword != null) {

            keyword = keyword.trim();

            if (keyword.isEmpty()) {
                keyword = null;
            }
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("ngayDat"),
                        Sort.Order.desc("maDH")));

        return donHangRepository.timKiemDonHangQuanLy(
                keyword,
                maDH,
                maTrangThai,
                maKH,
                tuNgay,
                denNgay,
                pageable)
                .map(this::chuyenSangSummaryDTO);
    }

    // ================= CHI TIẾT ĐƠN HÀNG =================

    /**
     * Lấy thông tin chi tiết một đơn hàng.
     */
    public AdminDonHangDetailDTO layChiTietDonHang(Integer maDH) {

        kiemTraMaHopLe(maDH, "Mã đơn hàng");

        DonHang donHang = donHangRepository.findById(maDH)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy đơn hàng"));

        return chuyenSangDetailDTO(donHang);
    }

    // ================= DANH SÁCH TRẠNG THÁI =================

    public List<LookupResponseDTO> layDanhSachTrangThai() {

        return trangThaiDonHangRepository
                .findAllByOrderByMaTrangThaiAsc()
                .stream()
                .map(trangThai -> new LookupResponseDTO(
                        trangThai.getMaTrangThai(),
                        trangThai.getTenTrangThai()))
                .toList();
    }

    // ================= CẬP NHẬT TRẠNG THÁI =================

    /**
     * Cập nhật trạng thái đơn hàng.
     * Tự động hoàn tồn kho khi hủy đơn hợp lệ.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminDonHangDetailDTO capNhatTrangThaiDonHang(
            Integer maDH,
            CapNhatTrangThaiDonHangRequestDTO request) {

        kiemTraMaHopLe(maDH, "Mã đơn hàng");

        if (request == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Thông tin cập nhật không được để trống");
        }

        kiemTraMaHopLe(
                request.getMaTrangThai(),
                "Mã trạng thái mới");

        kiemTraMaHopLe(
                request.getMaTrangThaiHienTai(),
                "Mã trạng thái hiện tại");

        // Khóa đơn hàng để tránh cập nhật đồng thời
        DonHang donHang = khoaDonHang(maDH);

        Integer trangThaiHienTai = donHang
                .getTrangThaiDonHang()
                .getMaTrangThai();

        Integer trangThaiMoi = request.getMaTrangThai();

        // Kiểm tra dữ liệu FE có bị cũ hay không
        if (!Objects.equals(
                trangThaiHienTai,
                request.getMaTrangThaiHienTai())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trạng thái đơn hàng đã thay đổi. "
                    + "Vui lòng tải lại dữ liệu");
        }

        TrangThaiDonHang trangThai =
                trangThaiDonHangRepository.findById(trangThaiMoi)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trạng thái đơn hàng không tồn tại"));

        // Không xử lý lại nếu trạng thái không thay đổi
        // Tránh hoàn kho hai lần
        if (Objects.equals(trangThaiHienTai, trangThaiMoi)) {

            return chuyenSangDetailDTO(donHang);
        }

        // Xử lý hủy đơn hàng
        if (trangThaiMoi == DA_HUY) {

            xuLyHuyDonHang(donHang);

        } else {

            var payment = thanhToanRepository.findByDonHang_MaDH(maDH)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Thiếu thông tin thanh toán"));
            if (!"COD".equals(payment.getPhuongThuc()) && !"DA_THANH_TOAN".equals(payment.getTrangThai()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn trả trước chưa nhận được tiền.");

            // Kiểm tra quy trình chuyển trạng thái thông thường
            if (!kiemTraChuyenTrangThai(
                    trangThaiHienTai,
                    trangThaiMoi)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Không thể chuyển sang trạng thái yêu cầu");
            }
        }

        // Cập nhật trạng thái đơn hàng
        donHang.setTrangThaiDonHang(trangThai);
        donHangRepository.recordStatus(donHang.getMaDH(), trangThai.getMaTrangThai());

        DonHang donHangDaLuu =
                donHangRepository.saveAndFlush(donHang);

        return chuyenSangDetailDTO(donHangDaLuu);
    }

    // ================= HỦY ĐƠN HÀNG =================

    /**
     * Kiểm tra điều kiện hủy và hoàn tồn kho.
     * Đơn hàng đã được khóa trước khi gọi phương thức này.
     */
    private void xuLyHuyDonHang(DonHang donHang) {

        Integer maDH = donHang.getMaDH();

        Integer trangThaiHienTai = donHang
                .getTrangThaiDonHang()
                .getMaTrangThai();

        // Chỉ cho phép hủy trước khi giao hàng
        if (!Objects.equals(trangThaiHienTai, CHO_XAC_NHAN)
                && !Objects.equals(trangThaiHienTai, DA_XAC_NHAN)
                && !Objects.equals(trangThaiHienTai, DANG_CHUAN_BI)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể hủy đơn hàng ở trạng thái hiện tại");
        }

        // Khóa thông tin thanh toán
        ThanhToan thanhToan = thanhToanRepository
                .findByMaDHForUpdate(maDH)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Đơn hàng chưa có thông tin thanh toán"));

        // Đơn chưa thanh toán được phép hủy và hoàn kho.

        // Không cho phép hủy đơn đã thanh toán
        if (!CHUA_THANH_TOAN.equals(thanhToan.getTrangThai())
                || thanhToan.getNgayThanhToan() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể hủy đơn hàng đã thanh toán "
                    + "hoặc có dữ liệu thanh toán không hợp lệ");
        }

        // Kiểm tra số tiền thanh toán
        if (thanhToan.getSoTien() == null
                || donHang.getTongTien() == null
                || thanhToan.getSoTien()
                .compareTo(donHang.getTongTien()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Số tiền thanh toán không khớp tổng đơn hàng");
        }

        // Hoàn lại sản phẩm vào đúng kho đã xuất
        hoanTonKhoService.hoanTonKho(maDH);
    }

    // ================= CẬP NHẬT THANH TOÁN =================

    /**
     * Xác nhận thanh toán COD sau khi giao hàng thành công.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminDonHangDetailDTO capNhatThanhToan(
            Integer maDH,
            CapNhatThanhToanRequestDTO request) {

        kiemTraMaHopLe(maDH, "Mã đơn hàng");

        if (request == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Thông tin thanh toán không được để trống");
        }

        if (!DA_THANH_TOAN.equals(
                request.getTrangThaiThanhToan())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái thanh toán mới không hợp lệ");
        }

        String trangThaiYeuCau =
                request.getTrangThaiThanhToanHienTai();

        if (!CHUA_THANH_TOAN.equals(trangThaiYeuCau)
                && !DA_THANH_TOAN.equals(trangThaiYeuCau)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái thanh toán hiện tại không hợp lệ");
        }

        DonHang donHang = khoaDonHang(maDH);

        Integer maTrangThai = donHang
                .getTrangThaiDonHang()
                .getMaTrangThai();

        if (Objects.equals(maTrangThai, DA_HUY)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể thanh toán đơn hàng đã hủy");
        }

        if (!Objects.equals(maTrangThai, DA_GIAO)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Chỉ được xác nhận thanh toán COD "
                    + "khi đơn hàng đã giao");
        }

        ThanhToan thanhToan = thanhToanRepository
                .findByMaDHForUpdate(maDH)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy thông tin thanh toán"));

        if (!COD.equals(thanhToan.getPhuongThuc())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Chỉ hỗ trợ xác nhận thanh toán COD");
        }

        if (!Objects.equals(
                thanhToan.getTrangThai(),
                trangThaiYeuCau)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trạng thái thanh toán đã thay đổi. "
                    + "Vui lòng tải lại dữ liệu");
        }

        boolean daThanhToan = DA_THANH_TOAN.equals(thanhToan.getTrangThai());
        if (daThanhToan != (thanhToan.getNgayThanhToan() != null)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ngày thanh toán không khớp trạng thái thanh toán");
        }

        if (thanhToan.getSoTien() == null
                || donHang.getTongTien() == null
                || thanhToan.getSoTien()
                .compareTo(donHang.getTongTien()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Số tiền thanh toán không khớp tổng đơn hàng");
        }

        if (daThanhToan) {
            return chuyenSangDetailDTO(donHang);
        }

        thanhToan.setTrangThai(DA_THANH_TOAN);

        thanhToan.setNgayThanhToan(LocalDateTime.now());

        thanhToanRepository.saveAndFlush(thanhToan);

        return chuyenSangDetailDTO(donHang);
    }

    // ================= KIỂM TRA CHUYỂN TRẠNG THÁI =================

    private boolean kiemTraChuyenTrangThai(
            Integer trangThaiHienTai,
            Integer trangThaiMoi) {

        if (trangThaiHienTai == null || trangThaiMoi == null) {
            return false;
        }

        return switch (trangThaiHienTai) {

            case CHO_XAC_NHAN ->
                    trangThaiMoi == DA_XAC_NHAN;

            case DA_XAC_NHAN ->
                    trangThaiMoi == DANG_CHUAN_BI;

            case DANG_CHUAN_BI ->
                    trangThaiMoi == DANG_GIAO;

            case DANG_GIAO ->
                    trangThaiMoi == DA_GIAO;

            default -> false;
        };
    }

    // ================= KHÓA ĐƠN HÀNG =================

    private DonHang khoaDonHang(Integer maDH) {

        return donHangRepository.findByMaDHForUpdate(maDH)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy đơn hàng"));
    }

    // ================= VALIDATION =================

    private void kiemTraMaHopLe(Integer id, String tenTruong) {

        if (id == null || id <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    tenTruong + " phải lớn hơn 0");
        }
    }

    private void kiemTraPhanTrang(int page, int size) {

        if (page < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Số trang không được nhỏ hơn 0");
        }

        if (size < 1 || size > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Kích thước trang phải từ 1 đến 100");
        }
    }

    // ================= CHUYỂN ĐỔI DTO =================

    private AdminDonHangSummaryDTO chuyenSangSummaryDTO(
            DonHang donHang) {

        AdminDonHangSummaryDTO dto =
                new AdminDonHangSummaryDTO();

        ThanhToan thanhToan = thanhToanRepository
                .findByDonHang_MaDH(donHang.getMaDH())
                .orElse(null);

        ganThongTinCoBan(dto, donHang, thanhToan);

        return dto;
    }

    private AdminDonHangDetailDTO chuyenSangDetailDTO(
            DonHang donHang) {

        AdminDonHangDetailDTO dto =
                new AdminDonHangDetailDTO();

        ThanhToan thanhToan = thanhToanRepository
                .findByDonHang_MaDH(donHang.getMaDH())
                .orElse(null);

        ganThongTinCoBan(dto, donHang, thanhToan);

        dto.setTinhThanh(donHang.getTinhThanh());
        dto.setQuanHuyen(donHang.getQuanHuyen());
        dto.setPhuongXa(donHang.getPhuongXa());
        dto.setDiaChiChiTiet(donHang.getDiaChiChiTiet());

        if (thanhToan != null) {

            dto.setMaTT(thanhToan.getMaTT());

            dto.setSoTienThanhToan(thanhToan.getSoTien());

            dto.setNgayThanhToan(thanhToan.getNgayThanhToan());
        }

        List<ChiTietDonHangResponseDTO> danhSachSanPham =
                chiTietDonHangRepository
                .findByDonHang_MaDHOrderByMaCTDHAsc(
                        donHang.getMaDH())
                .stream()
                .map(chiTiet -> new ChiTietDonHangResponseDTO(
                        chiTiet.getPhienBan().getMaPB(),
                        chiTiet.getPhienBan()
                                .getSanPham()
                                .getTenSP(),
                        chiTiet.getSoLuong(),
                        chiTiet.getDonGia(),
                        chiTiet.getThanhTien()))
                .toList();

        dto.setDanhSachSanPham(danhSachSanPham);

        return dto;
    }

    // ================= GÁN THÔNG TIN CHUNG =================

    private void ganThongTinCoBan(
            AdminDonHangSummaryDTO dto,
            DonHang donHang,
            ThanhToan thanhToan) {

        dto.setMaDH(donHang.getMaDH());

        dto.setMaKH(donHang.getKhachHang().getMaKH());

        dto.setHoTenNguoiNhan(donHang.getHoTenNguoiNhan());

        dto.setSoDienThoaiNguoiNhan(
                donHang.getSoDienThoaiNguoiNhan());

        dto.setNgayDat(donHang.getNgayDat());

        dto.setTongTien(donHang.getTongTien());

        dto.setMaTrangThai(
                donHang.getTrangThaiDonHang().getMaTrangThai());

        dto.setTrangThaiDonHang(
                donHang.getTrangThaiDonHang().getTenTrangThai());

        if (thanhToan != null) {

            dto.setPhuongThucThanhToan(
                    thanhToan.getPhuongThuc());

            dto.setTrangThaiThanhToan(
                    thanhToan.getTrangThai());
        }
    }
}
