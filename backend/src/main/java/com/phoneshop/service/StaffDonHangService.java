
package com.phoneshop.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.CapNhatTrangThaiDonHangRequestDTO;
import com.phoneshop.dto.ChiTietDonHangResponseDTO;
import com.phoneshop.dto.PhanTrangResponseDTO;
import com.phoneshop.dto.StaffDonHangDTO;
import com.phoneshop.dto.StaffDonHangDetailDTO;
import com.phoneshop.dto.StaffDonHangThongKeDTO;
import com.phoneshop.entity.ChiTietDonHang;
import com.phoneshop.entity.DonHang;
import com.phoneshop.entity.PhanBoTonKho;
import com.phoneshop.entity.ThanhToan;
import com.phoneshop.entity.TonKho;
import com.phoneshop.entity.TrangThaiDonHang;
import com.phoneshop.repository.ChiTietDonHangRepository;
import com.phoneshop.repository.DonHangRepository;
import com.phoneshop.repository.PhanBoTonKhoRepository;
import com.phoneshop.repository.ThanhToanRepository;
import com.phoneshop.repository.TonKhoRepository;
import com.phoneshop.repository.TrangThaiDonHangRepository;

/**
 * Service xử lý nghiệp vụ quản lý đơn hàng dành cho nhân viên và quản trị viên.
 */
@Service
public class StaffDonHangService {

	private final DonHangRepository donHangRepository;
	private final ChiTietDonHangRepository chiTietDonHangRepository;
	private final ThanhToanRepository thanhToanRepository;
	private final TrangThaiDonHangRepository trangThaiDonHangRepository;
	private final NhanVienAccessService nhanVienAccessService;
	private final PhanBoTonKhoRepository phanBoTonKhoRepository;
	private final TonKhoRepository tonKhoRepository;

	public StaffDonHangService(DonHangRepository donHangRepository, ChiTietDonHangRepository chiTietDonHangRepository,
			ThanhToanRepository thanhToanRepository, TrangThaiDonHangRepository trangThaiDonHangRepository,
			NhanVienAccessService nhanVienAccessService, PhanBoTonKhoRepository phanBoTonKhoRepository,
			TonKhoRepository tonKhoRepository) {

		this.donHangRepository = donHangRepository;
		this.chiTietDonHangRepository = chiTietDonHangRepository;
		this.thanhToanRepository = thanhToanRepository;
		this.trangThaiDonHangRepository = trangThaiDonHangRepository;
		this.nhanVienAccessService = nhanVienAccessService;
		this.phanBoTonKhoRepository = phanBoTonKhoRepository;
		this.tonKhoRepository = tonKhoRepository;
	}

	/**
	 * Thống kê số lượng đơn hàng dành cho STAFF và ADMIN.
	 */
	@Transactional(readOnly = true)
	public StaffDonHangThongKeDTO thongKeDonHang(String cognitoSub) {

		// Kiểm tra tài khoản nhân viên đang hoạt động.
		nhanVienAccessService.kiemTraNhanVienHoatDong(cognitoSub);

		// Truy vấn thống kê đơn hàng từ MySQL.
		List<Object[]> ketQua = donHangRepository.thongKeTheoTrangThai();

		// Lưu số lượng đơn hàng theo từng mã trạng thái.
		Map<Integer, Long> thongKe = new HashMap<>();

		long tongDonHang = 0L;

		// Duyệt kết quả thống kê.
		for (Object[] dong : ketQua) {

			Integer maTrangThai = ((Number) dong[0]).intValue();

			Long soLuong = ((Number) dong[1]).longValue();

			thongKe.put(maTrangThai, soLuong);

			tongDonHang += soLuong;
		}

		// Trả về thống kê đầy đủ các trạng thái đơn hàng.
		return new StaffDonHangThongKeDTO(tongDonHang, thongKe.getOrDefault(1, 0L), thongKe.getOrDefault(2, 0L),
				thongKe.getOrDefault(3, 0L), thongKe.getOrDefault(4, 0L), thongKe.getOrDefault(5, 0L),
				thongKe.getOrDefault(6, 0L));
	}

	/**
	 * Tìm kiếm, lọc và phân trang đơn hàng dành cho STAFF và ADMIN.
	 */
	@Transactional(readOnly = true)
	public PhanTrangResponseDTO<StaffDonHangDTO> timKiemDonHang(String keyword, Integer maTrangThai, int page, int size,
			String cognitoSub) {

		// Kiểm tra tài khoản nhân viên đang hoạt động.
		nhanVienAccessService.kiemTraNhanVienHoatDong(cognitoSub);

		// Kiểm tra số trang.
		if (page < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số trang không được nhỏ hơn 0");
		}

		// Kiểm tra kích thước trang.
		if (size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kích thước trang phải từ 1 đến 100");
		}

		// Chuẩn hóa từ khóa tìm kiếm.
		String tuKhoa = keyword == null ? "" : keyword.trim();

		// Giới hạn độ dài từ khóa.
		if (tuKhoa.length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Từ khóa không được vượt quá 100 ký tự");
		}

		// Kiểm tra mã trạng thái nếu có yêu cầu lọc.
		if (maTrangThai != null) {

			if (maTrangThai <= 0 || !trangThaiDonHangRepository.existsById(maTrangThai)) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái đơn hàng không hợp lệ");
			}
		}

		// Tạo thông tin phân trang.
		Pageable pageable = PageRequest.of(page, size);

		// Truy vấn đơn hàng từ MySQL.
		Page<DonHang> ketQua = donHangRepository.timKiemDonHang(tuKhoa, maTrangThai, pageable);

		// Chuyển Entity sang DTO.
		Page<StaffDonHangDTO> ketQuaDTO = ketQua.map(this::chuyenSangDTO);

		// Trả về dữ liệu kèm thông tin phân trang.
		return new PhanTrangResponseDTO<>(ketQuaDTO);
	}

	@Transactional(readOnly = true)
	public List<StaffDonHangDTO> layDanhSachDonHang(String cognitoSub) {

		// Kiểm tra tài khoản nhân viên đang hoạt động.
		nhanVienAccessService.kiemTraNhanVienHoatDong(cognitoSub);

		return donHangRepository.findAllByOrderByNgayDatDescMaDHDesc().stream().map(this::chuyenSangDTO)
				.collect(Collectors.toList());
	}

	/**
	 * Lấy thông tin chi tiết đơn hàng.
	 */
	@Transactional(readOnly = true)
	public StaffDonHangDetailDTO layChiTietDonHang(Integer maDH, String cognitoSub) {

		// Kiểm tra tài khoản nhân viên đang hoạt động.
		nhanVienAccessService.kiemTraNhanVienHoatDong(cognitoSub);

		// Kiểm tra mã đơn hàng.
		if (maDH == null || maDH <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã đơn hàng không hợp lệ");
		}

		// Tìm đơn hàng trong MySQL.
		DonHang donHang = donHangRepository.findById(maDH)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));

		// Lấy danh sách sản phẩm thuộc đơn hàng.
		List<ChiTietDonHangResponseDTO> danhSachSanPham = chiTietDonHangRepository
				.findByDonHang_MaDHOrderByMaCTDHAsc(maDH).stream()
				.map(chiTiet -> new ChiTietDonHangResponseDTO(chiTiet.getPhienBan().getMaPB(),
						chiTiet.getPhienBan().getSanPham().getTenSP(), chiTiet.getSoLuong(), chiTiet.getDonGia(),
						chiTiet.getThanhTien()))
				.toList();

		// Lấy thông tin thanh toán.
		ThanhToan thanhToan = thanhToanRepository.findByDonHang_MaDH(maDH).orElse(null);

		// Trả về DTO chi tiết đơn hàng.
		return new StaffDonHangDetailDTO(donHang.getMaDH(), donHang.getTrangThaiDonHang().getMaTrangThai(),
				donHang.getTrangThaiDonHang().getTenTrangThai(), donHang.getNgayDat(), donHang.getHoTenNguoiNhan(),
				donHang.getSoDienThoaiNguoiNhan(), donHang.getTinhThanh(), donHang.getQuanHuyen(),
				donHang.getPhuongXa(), donHang.getDiaChiChiTiet(), donHang.getTongTien(), danhSachSanPham,
				thanhToan != null ? thanhToan.getMaTT() : null, thanhToan != null ? thanhToan.getPhuongThuc() : null,
				thanhToan != null ? thanhToan.getTrangThai() : null, thanhToan != null ? thanhToan.getSoTien() : null,
				thanhToan != null ? thanhToan.getNgayThanhToan() : null);
	}

	/**
	 * Cập nhật trạng thái đơn hàng dành cho STAFF và ADMIN.
	 */
	@Transactional
	public StaffDonHangDTO capNhatTrangThaiDonHang(Integer maDH, CapNhatTrangThaiDonHangRequestDTO request,
			String cognitoSub) {

		// Kiểm tra tài khoản nhân viên đang hoạt động.
		nhanVienAccessService.kiemTraNhanVienHoatDong(cognitoSub);

		// Kiểm tra mã đơn hàng.
		if (maDH == null || maDH <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã đơn hàng không hợp lệ");
		}

		// Kiểm tra dữ liệu cập nhật.
		if (request == null || request.getMaTrangThai() == null || request.getMaTrangThai() <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã trạng thái không hợp lệ");
		}

		// Tìm và khóa đơn hàng trong transaction.
		DonHang donHang = donHangRepository.findByMaDHForUpdate(maDH)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));

		// Lấy mã trạng thái hiện tại và trạng thái mới.
		Integer trangThaiHienTai = donHang.getTrangThaiDonHang().getMaTrangThai();

		Integer trangThaiMoi = request.getMaTrangThai();

		// Kiểm tra trạng thái mới có tồn tại trong MySQL.
		TrangThaiDonHang trangThai = trangThaiDonHangRepository.findById(trangThaiMoi).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái đơn hàng không tồn tại"));

		// Không cập nhật nếu trạng thái không thay đổi.
		if (trangThaiHienTai.equals(trangThaiMoi)) {
			return chuyenSangDTO(donHang);
		}

		// Chức năng hủy đơn hàng sẽ được xử lý riêng.
		if (trangThaiMoi == 6) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Vui lòng sử dụng chức năng hủy đơn hàng");
		}

		var payment = thanhToanRepository.findByDonHang_MaDH(maDH)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Thiếu thông tin thanh toán"));
            if (!"COD".equals(payment.getPhuongThuc()) && !"DA_THANH_TOAN".equals(payment.getTrangThai()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn trả trước chưa nhận được tiền.");

            // Kiểm tra quy tắc chuyển trạng thái.
		if (!kiemTraChuyenTrangThai(trangThaiHienTai, trangThaiMoi)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể chuyển sang trạng thái này");
		}

		// Khi chuyển từ Đang giao sang Đã giao,
		// phải xác nhận đã thu đủ tiền COD.
		if (trangThaiHienTai == 4 && trangThaiMoi == 5) {
			xacNhanThanhToanCOD(donHang, request);
		}

		donHang.setTrangThaiDonHang(trangThai);
		donHangRepository.recordStatus(donHang.getMaDH(), trangThai.getMaTrangThai());

		DonHang donHangDaCapNhat = donHangRepository.save(donHang);

		return chuyenSangDTO(donHangDaCapNhat);
	}

	/**
	 * Hủy đơn hàng dành cho STAFF và ADMIN.
	 */
	@Transactional
	public StaffDonHangDTO huyDonHang(Integer maDH, String cognitoSub) {

		// Kiểm tra tài khoản nhân viên đang hoạt động.
		nhanVienAccessService.kiemTraNhanVienHoatDong(cognitoSub);

		return cancelLocked(maDH, null);
    }

    @Transactional
    public void cancelByCustomer(Integer maDH, String subject) {
        if (subject == null || subject.isBlank()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        cancelLocked(maDH, subject);
    }

    private StaffDonHangDTO cancelLocked(Integer maDH, String customer) {
        // Kiểm tra mã đơn hàng.
		if (maDH == null || maDH <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã đơn hàng không hợp lệ");
		}

		// Tìm và khóa đơn hàng.
		DonHang donHang = donHangRepository.findByMaDHForUpdate(maDH)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));

		if (customer != null) {
            var owner = donHang.getKhachHang();
            if (owner == null || !customer.equals(owner.getCognitoSub()) || !Boolean.TRUE.equals(owner.getTrangThai()))
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if (donHang.getTrangThaiDonHang().getMaTrangThai() != 1)
                throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        // Lấy trạng thái hiện tại.
		Integer trangThaiHienTai = donHang.getTrangThaiDonHang().getMaTrangThai();

		// Đơn hàng đã hủy thì không hoàn kho lần nữa.
		if (trangThaiHienTai == 6) {
			return chuyenSangDTO(donHang);
		}

		// Chỉ cho phép hủy đơn hàng ở trạng thái 1, 2, 3.
		if (!List.of(1, 2, 3).contains(trangThaiHienTai)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể hủy đơn hàng ở trạng thái hiện tại");
		}

		// Kiểm tra thông tin thanh toán của đơn hàng.
		ThanhToan thanhToan = thanhToanRepository.findByDonHang_MaDH(maDH).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng không có thông tin thanh toán"));

		// Đơn chưa thanh toán được phép hủy và hoàn kho.

		// Chỉ cho phép hủy đơn hàng chưa thanh toán.
		if (!"CHUA_THANH_TOAN".equals(thanhToan.getTrangThai())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Không thể hủy đơn hàng do trạng thái thanh toán không hợp lệ");
		}

		// Lấy danh sách chi tiết đơn hàng.
		List<ChiTietDonHang> danhSachChiTiet = chiTietDonHangRepository.findByDonHang_MaDHOrderByMaCTDHAsc(maDH);

		// Kiểm tra đơn hàng có sản phẩm hay không.
		if (danhSachChiTiet.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng không có chi tiết sản phẩm");
		}

		// Lấy toàn bộ dữ liệu phân bổ tồn kho.
		List<PhanBoTonKho> danhSachPhanBo = phanBoTonKhoRepository.findByChiTietDonHang_DonHang_MaDH(maDH);

		// Không cho phép tự động hoàn kho nếu thiếu dữ liệu phân bổ.
		if (danhSachPhanBo.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng không có dữ liệu phân bổ tồn kho");
		}

		// Lưu tổng số lượng phân bổ theo mã chi tiết đơn hàng.
		Map<Integer, Integer> tongPhanBoTheoChiTiet = new HashMap<>();

		// Kiểm tra từng bản ghi phân bổ.
		for (PhanBoTonKho phanBo : danhSachPhanBo) {

			ChiTietDonHang chiTiet = phanBo.getChiTietDonHang();
			TonKho tonKho = phanBo.getTonKho();

			// Kiểm tra số lượng phân bổ hợp lệ.
			if (phanBo.getSoLuong() == null || phanBo.getSoLuong() <= 0) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Số lượng phân bổ tồn kho không hợp lệ");
			}

			// Kiểm tra phiên bản sản phẩm có khớp với tồn kho không.
			if (!chiTiet.getPhienBan().getMaPB().equals(tonKho.getPhienBan().getMaPB())) {

				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Dữ liệu phân bổ tồn kho không khớp phiên bản sản phẩm");
			}

			// Cộng dồn số lượng đã phân bổ.
			tongPhanBoTheoChiTiet.merge(chiTiet.getMaCTDH(), phanBo.getSoLuong(), Integer::sum);
		}

		// Đối chiếu số lượng phân bổ với số lượng đặt hàng.
		for (ChiTietDonHang chiTiet : danhSachChiTiet) {

			Integer tongPhanBo = tongPhanBoTheoChiTiet.getOrDefault(chiTiet.getMaCTDH(), 0);

			if (!tongPhanBo.equals(chiTiet.getSoLuong())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Số lượng phân bổ không khớp chi tiết đơn hàng: " + chiTiet.getMaCTDH());
			}
		}

		// Gom số lượng cần hoàn trả theo mã phiên bản và mã tồn kho.
		Map<Integer, Map<Integer, Integer>> danhSachHoanKho = new TreeMap<>();

		for (PhanBoTonKho phanBo : danhSachPhanBo) {

			Integer maPB = phanBo.getChiTietDonHang().getPhienBan().getMaPB();

			Integer maTonKho = phanBo.getTonKho().getMaTonKho();

			danhSachHoanKho.computeIfAbsent(maPB, key -> new TreeMap<>()).merge(maTonKho, phanBo.getSoLuong(),
					Math::addExact);
		}

		// Khóa và hoàn trả tồn kho theo thứ tự mã phiên bản tăng dần.
		for (Map.Entry<Integer, Map<Integer, Integer>> entry : danhSachHoanKho.entrySet()) {

			Integer maPB = entry.getKey();

			Map<Integer, Integer> soLuongHoanTheoKho = entry.getValue();

			// Khóa các bản ghi tồn kho của phiên bản sản phẩm.
			List<TonKho> danhSachTonKho = tonKhoRepository.findByMaPBForUpdate(maPB);

			// Lưu các bản ghi tồn kho đã được khóa.
			Map<Integer, TonKho> tonKhoDaKhoa = new HashMap<>();

			for (TonKho tonKho : danhSachTonKho) {
				tonKhoDaKhoa.put(tonKho.getMaTonKho(), tonKho);
			}

			// Hoàn trả sản phẩm về đúng kho ban đầu.
			for (Map.Entry<Integer, Integer> khoEntry : soLuongHoanTheoKho.entrySet()) {

				Integer maTonKho = khoEntry.getKey();
				Integer soLuongHoan = khoEntry.getValue();

				TonKho tonKho = tonKhoDaKhoa.get(maTonKho);

				if (tonKho == null) {
					throw new ResponseStatusException(HttpStatus.CONFLICT,
							"Không tìm thấy tồn kho cần hoàn trả: " + maTonKho);
				}

				// Cộng lại số lượng tồn kho.
				tonKho.setSoLuongTon(Math.addExact(tonKho.getSoLuongTon(), soLuongHoan));

				// Lưu thay đổi tồn kho.
				tonKhoRepository.save(tonKho);
			}
		}

		// Tìm trạng thái đã hủy.
		TrangThaiDonHang trangThaiDaHuy = trangThaiDonHangRepository.findById(6)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
						"Không tìm thấy trạng thái đã hủy"));

		// Cập nhật trạng thái đơn hàng.
		donHang.setTrangThaiDonHang(trangThaiDaHuy);
		donHangRepository.recordStatus(donHang.getMaDH(), trangThaiDaHuy.getMaTrangThai());

		// Lưu đơn hàng.
		donHangRepository.save(donHang);

		// Trả về thông tin đơn hàng sau khi hủy.
		return chuyenSangDTO(donHang);
	}

	/**
	 * Chuyển Entity DonHang sang StaffDonHangDTO.
	 */
	private StaffDonHangDTO chuyenSangDTO(DonHang donHang) {

		return new StaffDonHangDTO(donHang.getMaDH(), donHang.getHoTenNguoiNhan(), donHang.getSoDienThoaiNguoiNhan(),
				donHang.getTrangThaiDonHang().getMaTrangThai(), donHang.getTrangThaiDonHang().getTenTrangThai(),
				donHang.getTongTien(), donHang.getNgayDat());
	}

	/**
	 * Kiểm tra trạng thái đơn hàng có được phép thay đổi không.
	 */
	private boolean kiemTraChuyenTrangThai(Integer trangThaiHienTai, Integer trangThaiMoi) {

		return switch (trangThaiHienTai) {
		case 1 -> trangThaiMoi == 2;
		case 2 -> trangThaiMoi == 3;
		case 3 -> trangThaiMoi == 4;
		case 4 -> trangThaiMoi == 5;
		default -> false;
		};
	}

	/**
	 * Xác nhận đã thu đủ tiền COD khi giao hàng thành công. Được gọi trong
	 * transaction cập nhật trạng thái đơn hàng.
	 */
	private void xacNhanThanhToanCOD(DonHang donHang, CapNhatTrangThaiDonHangRequestDTO request) {

		// Lấy thông tin thanh toán của đơn hàng.
		ThanhToan thanhToan = thanhToanRepository.findByDonHang_MaDH(donHang.getMaDH()).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng không có thông tin thanh toán"));

		if (!"COD".equals(thanhToan.getPhuongThuc()) && "DA_THANH_TOAN".equals(thanhToan.getTrangThai())) return;
		if (!"COD".equals(thanhToan.getPhuongThuc())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Chưa hỗ trợ xác nhận phương thức thanh toán này");
		}

		// Nhân viên phải xác nhận đã thu đủ tiền.
		if (!Boolean.TRUE.equals(request.getDaThuTienCOD())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng xác nhận đã thu đủ tiền COD");
		}

		// Kiểm tra số tiền thanh toán.
		if (thanhToan.getSoTien() == null || donHang.getTongTien() == null
				|| thanhToan.getSoTien().compareTo(donHang.getTongTien()) != 0) {

			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Số tiền thanh toán không khớp với tổng tiền đơn hàng");
		}

		// Kiểm tra trạng thái thanh toán hiện tại.
		if (!"CHUA_THANH_TOAN".equals(thanhToan.getTrangThai()) || thanhToan.getNgayThanhToan() != null) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Trạng thái thanh toán không hợp lệ");
		}

		// Cập nhật thông tin thanh toán.
		thanhToan.setTrangThai("DA_THANH_TOAN");
		thanhToan.setNgayThanhToan(LocalDateTime.now());

		// Lưu thông tin thanh toán.
		thanhToanRepository.save(thanhToan);
	}
}
