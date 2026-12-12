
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
import com.phoneshop.repository.PhanBoTonKhoRepository;
import com.phoneshop.repository.PhienBanRepository;
import com.phoneshop.repository.ThanhToanRepository;
import com.phoneshop.repository.TonKhoRepository;
import com.phoneshop.repository.TrangThaiDonHangRepository;

/**
 * Service xử lý nghiệp vụ đặt hàng và thanh toán COD.
 */
@Service
public class DonHangService {

	private final KhachHangRepository khachHangRepository;
	private final PhienBanRepository phienBanRepository;
	private final TonKhoRepository tonKhoRepository;
	private final DonHangRepository donHangRepository;
	private final ChiTietDonHangRepository chiTietDonHangRepository;
	private final ThanhToanRepository thanhToanRepository;
	private final TrangThaiDonHangRepository trangThaiDonHangRepository;
	private final GiaBanService giaBanService;
	private final PhanBoTonKhoRepository phanBoTonKhoRepository;

	public DonHangService(KhachHangRepository khachHangRepository, PhienBanRepository phienBanRepository,
			TonKhoRepository tonKhoRepository, DonHangRepository donHangRepository,
			ChiTietDonHangRepository chiTietDonHangRepository, ThanhToanRepository thanhToanRepository,
			TrangThaiDonHangRepository trangThaiDonHangRepository, GiaBanService giaBanService,
			PhanBoTonKhoRepository phanBoTonKhoRepository) {

		this.khachHangRepository = khachHangRepository;
		this.phienBanRepository = phienBanRepository;
		this.tonKhoRepository = tonKhoRepository;
		this.donHangRepository = donHangRepository;
		this.chiTietDonHangRepository = chiTietDonHangRepository;
		this.thanhToanRepository = thanhToanRepository;
		this.trangThaiDonHangRepository = trangThaiDonHangRepository;
		this.giaBanService = giaBanService;
		this.phanBoTonKhoRepository = phanBoTonKhoRepository;
	}

	/**
	 * Xử lý yêu cầu đặt hàng COD. Xác định khách hàng từ Cognito Sub đã xác thực.
	 */
	@Transactional
	public DatHangResponseDTO datHang(DatHangRequestDTO request, String cognitoSub) {

		// Kiểm tra thông tin đặt hàng.
		kiemTraDuLieuDatHang(request);

		// Xác định khách hàng đang hoạt động.
		KhachHang khachHang = layKhachHangHienTai(cognitoSub);

		// Tổng tiền của toàn bộ đơn hàng.
		BigDecimal tongTien = BigDecimal.ZERO;

		// Lưu giá sau khuyến mãi của từng phiên bản trong đơn hàng.
		Map<Integer, BigDecimal> bangGiaDatHang = new HashMap<>();

		// Lưu phân bổ tồn kho theo mã phiên bản sản phẩm.
		Map<Integer, List<PhanBoTonKho>> bangPhanBoTonKho = new HashMap<>();

		// Sắp xếp phiên bản theo maPB để khóa tồn kho nhất quán.
		List<ChiTietDatHangRequestDTO> danhSachSanPham = new ArrayList<>(request.getDanhSachSanPham());

		danhSachSanPham.sort(Comparator.comparing(ChiTietDatHangRequestDTO::getMaPB));

		// Kiểm tra tất cả phiên bản sản phẩm trong đơn hàng.
		for (ChiTietDatHangRequestDTO item : danhSachSanPham) {

			PhienBan phienBan = layPhienBan(item.getMaPB());

			// Khóa và kiểm tra tồn kho trước khi tính giá đặt hàng.
			List<TonKho> danhSachTonKho = khoaVaKiemTraTonKho(item.getMaPB(), item.getSoLuong());

			if (phienBan.getSanPham() == null || !Boolean.TRUE.equals(phienBan.getSanPham().getTrangThai())) {

				throw new IllegalArgumentException("Sản phẩm đã ngừng kinh doanh: " + item.getMaPB());
			}

			// Lấy giá gốc hiện tại từ MySQL.
			BigDecimal giaGoc = giaBanService.layGiaGoc(item.getMaPB());

			if (giaGoc == null || giaGoc.compareTo(BigDecimal.ZERO) <= 0) {
				throw new IllegalArgumentException("Phiên bản sản phẩm chưa có giá bán hợp lệ: " + item.getMaPB());
			}

			// Tính lại giá sau khuyến mãi tại Backend.
			BigDecimal giaSauGiam = giaBanService.tinhGiaSauGiam(item.getMaPB(), giaGoc, LocalDateTime.now());

			if (giaSauGiam == null || giaSauGiam.compareTo(BigDecimal.ZERO) <= 0 || giaSauGiam.compareTo(giaGoc) > 0) {

				throw new IllegalStateException("Giá bán sau khuyến mãi phải lớn hơn 0 "
						+ "và không vượt quá giá gốc. Phiên bản: " + item.getMaPB());
			}

			// Ghi nhận giá thực tế tại thời điểm xử lý đơn hàng.
			bangGiaDatHang.put(item.getMaPB(), giaSauGiam);

			/**
			 * Tính thành tiền của phiên bản sản phẩm. Sử dụng giá sau khuyến mãi do Backend
			 * tính lại.
			 */
			BigDecimal thanhTien = giaSauGiam.multiply(BigDecimal.valueOf(item.getSoLuong()));

			if (thanhTien.compareTo(BigDecimal.ZERO) < 0) {
				throw new IllegalStateException("Thành tiền sản phẩm không hợp lệ: " + item.getMaPB());
			}

			// Cộng thành tiền của sản phẩm vào tổng đơn hàng.
			tongTien = tongTien.add(thanhTien);

			// Trừ tồn kho và ghi nhận phân bổ từ từng kho.
			List<PhanBoTonKho> danhSachPhanBo = truTonKho(danhSachTonKho, item.getSoLuong());

			// Lưu tạm phân bổ theo mã phiên bản.
			bangPhanBoTonKho.put(item.getMaPB(), danhSachPhanBo);
		}

		if (tongTien.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalStateException("Tổng tiền đơn hàng phải lớn hơn 0");
		}

		// Khởi tạo đơn hàng COD với trạng thái Chờ xác nhận.
		DonHang donHang = taoDonHang(request, khachHang, tongTien);

		// Lưu đơn hàng vào MySQL.
		donHang = donHangRepository.save(donHang);

		// Lưu chi tiết từng sản phẩm thuộc đơn hàng.
		for (ChiTietDatHangRequestDTO item : danhSachSanPham) {

			// Lấy giá sau khuyến mãi đã tính trước đó.
			BigDecimal donGia = bangGiaDatHang.get(item.getMaPB());

			if (donGia == null) {
				throw new IllegalStateException("Không tìm thấy giá đặt hàng của phiên bản: " + item.getMaPB());
			}

			// Lấy phiên bản sản phẩm.
			PhienBan phienBan = layPhienBan(item.getMaPB());

			// Lưu và lấy chi tiết đơn hàng vừa tạo.
			ChiTietDonHang chiTiet = luuChiTietDonHang(donHang, phienBan, item.getSoLuong(), donGia);

			// Lấy danh sách phân bổ của phiên bản sản phẩm.
			List<PhanBoTonKho> danhSachPhanBo = bangPhanBoTonKho.get(item.getMaPB());

			// Kiểm tra dữ liệu phân bổ tồn kho.
			if (danhSachPhanBo == null || danhSachPhanBo.isEmpty()) {

				throw new IllegalStateException("Không tìm thấy phân bổ tồn kho của phiên bản: " + item.getMaPB());
			}

			// Kiểm tra tổng số lượng đã phân bổ.
			int tongSoLuongPhanBo = danhSachPhanBo.stream().mapToInt(PhanBoTonKho::getSoLuong).sum();

			if (tongSoLuongPhanBo != item.getSoLuong()) {
				throw new IllegalStateException("Số lượng phân bổ tồn kho không hợp lệ");
			}

			// Liên kết phân bổ với chi tiết đơn hàng.
			for (PhanBoTonKho phanBo : danhSachPhanBo) {
				phanBo.setChiTietDonHang(chiTiet);
			}

			// Lưu toàn bộ phân bổ vào MySQL.
			phanBoTonKhoRepository.saveAll(danhSachPhanBo);
		}

		// Lưu thông tin thanh toán COD cho đơn hàng.
		luuThanhToanCOD(donHang, tongTien);

		// Trả về thông tin đơn hàng sau khi xử lý thành công.
		return new DatHangResponseDTO(donHang.getMaDH(), donHang.getTongTien(),
				donHang.getTrangThaiDonHang().getTenTrangThai(), "COD", "CHUA_THANH_TOAN", donHang.getNgayDat());

	}

	/**
	 * Lấy danh sách đơn hàng của khách hàng đang đăng nhập. Khách hàng được xác
	 * định từ Cognito Sub đã xác thực.
	 */
	@Transactional(readOnly = true)
	public List<DonHangSummaryDTO> layDanhSachDonHang(String cognitoSub) {

		// Xác định khách hàng từ Cognito.
		KhachHang khachHang = layKhachHangHienTai(cognitoSub);

		// Chỉ lấy những đơn hàng thuộc khách hàng này.
		List<DonHang> danhSachDonHang = donHangRepository
				.findByKhachHang_MaKHOrderByNgayDatDescMaDHDesc(khachHang.getMaKH());

		// Chuyển Entity thành DTO trước khi trả về Frontend.
		return danhSachDonHang.stream()
				.map(donHang -> new DonHangSummaryDTO(donHang.getMaDH(),
						donHang.getTrangThaiDonHang().getTenTrangThai(), donHang.getTongTien(), donHang.getNgayDat()))
				.toList();
	}

	/**
	 * Lấy chi tiết đơn hàng của khách hàng đang đăng nhập. Chỉ cho phép xem đơn
	 * hàng thuộc chính khách hàng đó.
	 */
	@Transactional(readOnly = true)
	public DonHangDetailDTO layChiTietDonHang(Integer maDH, String cognitoSub) {

		// Xác định khách hàng từ Cognito.
		KhachHang khachHang = layKhachHangHienTai(cognitoSub);

		// Tìm đơn hàng trong MySQL.
		DonHang donHang = donHangRepository.findById(maDH)
				.orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng"));

		// Kiểm tra đơn hàng có thuộc khách hàng đang đăng nhập không.
		if (!donHang.getKhachHang().getMaKH().equals(khachHang.getMaKH())) {
			throw new org.springframework.security.access.AccessDeniedException("Bạn không có quyền xem đơn hàng này");
		}

		// Lấy danh sách sản phẩm trong đơn hàng.
		List<ChiTietDonHangResponseDTO> danhSachSanPham = chiTietDonHangRepository
				.findByDonHang_MaDHOrderByMaCTDHAsc(maDH).stream()
				.map(chiTiet -> new ChiTietDonHangResponseDTO(chiTiet.getPhienBan().getMaPB(),
						chiTiet.getPhienBan().getSanPham().getTenSP(), chiTiet.getSoLuong(), chiTiet.getDonGia(),
						chiTiet.getThanhTien()))
				.toList();

		// Trả về thông tin đơn hàng và danh sách sản phẩm.
		return new DonHangDetailDTO(donHang.getMaDH(), donHang.getTrangThaiDonHang().getTenTrangThai(),
				donHang.getNgayDat(), donHang.getHoTenNguoiNhan(), donHang.getSoDienThoaiNguoiNhan(),
				donHang.getTinhThanh(), donHang.getQuanHuyen(), donHang.getPhuongXa(), donHang.getDiaChiChiTiet(),
				donHang.getTongTien(), danhSachSanPham);
	}

	/**
	 * Kiểm tra thông tin đặt hàng trước khi xử lý.
	 */
	private void kiemTraDuLieuDatHang(DatHangRequestDTO request) {

		if (request == null) {
			throw new IllegalArgumentException("Thông tin đặt hàng không được để trống");
		}

		if (request.getHoTenNguoiNhan() == null || request.getHoTenNguoiNhan().isBlank()) {
			throw new IllegalArgumentException("Vui lòng nhập họ tên người nhận");
		}

		if (request.getSoDienThoaiNguoiNhan() == null || !request.getSoDienThoaiNguoiNhan().matches("^0[0-9]{9}$")) {
			throw new IllegalArgumentException("Số điện thoại người nhận không hợp lệ");
		}

		String loaiDiaChi = request.getLoaiDiaChi();

		if (!"NEW".equals(loaiDiaChi) && !"OLD".equals(loaiDiaChi)) {
			throw new IllegalArgumentException("Loại địa chỉ giao hàng không hợp lệ");
		}

		if (request.getTinhThanh() == null || request.getTinhThanh().isBlank() || request.getPhuongXa() == null
				|| request.getPhuongXa().isBlank() || request.getDiaChiChiTiet() == null
				|| request.getDiaChiChiTiet().isBlank()) {
			throw new IllegalArgumentException("Vui lòng nhập đầy đủ địa chỉ giao hàng");
		}

		if ("OLD".equals(loaiDiaChi) && (request.getQuanHuyen() == null || request.getQuanHuyen().isBlank())) {
			throw new IllegalArgumentException("Vui lòng chọn Quận/Huyện đối với địa chỉ trước sáp nhập");
		}

		if (request.getHoTenNguoiNhan().trim().length() > 100 || request.getTinhThanh().trim().length() > 100
				|| (request.getQuanHuyen() != null && request.getQuanHuyen().trim().length() > 100)
				|| request.getPhuongXa().trim().length() > 100 || request.getDiaChiChiTiet().trim().length() > 255) {

			throw new IllegalArgumentException("Thông tin người nhận hoặc địa chỉ vượt quá độ dài cho phép");
		}

		if (request.getDanhSachSanPham() == null || request.getDanhSachSanPham().isEmpty()) {
			throw new IllegalArgumentException("Đơn hàng phải có ít nhất một sản phẩm");
		}

		Set<Integer> danhSachMaPB = new HashSet<>();

		for (ChiTietDatHangRequestDTO item : request.getDanhSachSanPham()) {

			if (item == null || item.getMaPB() == null || item.getSoLuong() == null || item.getSoLuong() <= 0) {
				throw new IllegalArgumentException("Thông tin phiên bản hoặc số lượng không hợp lệ");
			}

			if (!danhSachMaPB.add(item.getMaPB())) {
				throw new IllegalArgumentException("Phiên bản sản phẩm bị trùng trong đơn hàng: " + item.getMaPB());
			}
		}

	}

	/**
	 * Xác định khách hàng đang hoạt động từ Cognito Sub đã được Spring Security xác
	 * thực.
	 */
	private KhachHang layKhachHangHienTai(String cognitoSub) {

		if (cognitoSub == null || cognitoSub.isBlank()) {
			throw new AccessDeniedException("Không xác định được danh tính khách hàng");
		}

		return khachHangRepository.findByCognitoSubAndTrangThai(cognitoSub, true).orElseThrow(
				() -> new AccessDeniedException("Tài khoản khách hàng chưa được liên kết hoặc đã bị khóa"));
	}

	/**
	 * Kiểm tra phiên bản sản phẩm có tồn tại trong MySQL.
	 */
	private PhienBan layPhienBan(Integer maPB) {

		if (maPB == null || maPB <= 0) {
			throw new IllegalArgumentException("Mã phiên bản sản phẩm không hợp lệ");
		}

		return phienBanRepository.findById(maPB)
				.orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên bản sản phẩm: " + maPB));
	}

	/**
	 * Khóa và kiểm tra tồn kho của một phiên bản sản phẩm. Chỉ được gọi trong
	 * transaction đang hoạt động.
	 */
	private List<TonKho> khoaVaKiemTraTonKho(Integer maPB, Integer soLuongDat) {

		if (maPB == null || soLuongDat == null || soLuongDat <= 0) {
			throw new IllegalArgumentException("Thông tin kiểm tra tồn kho không hợp lệ");
		}

		// Khóa các bản ghi tồn kho của phiên bản sản phẩm.
		List<TonKho> danhSachTonKho = tonKhoRepository.findByMaPBForUpdate(maPB);

		long tongSoLuongTon = 0;

		for (TonKho tonKho : danhSachTonKho) {
			Integer soLuongTon = tonKho.getSoLuongTon();

			if (soLuongTon == null || soLuongTon < 0) {
				throw new IllegalStateException("Dữ liệu tồn kho không hợp lệ: " + maPB);
			}

			tongSoLuongTon += soLuongTon;
		}

		if (tongSoLuongTon < soLuongDat) {
			throw new IllegalArgumentException(
					"Không đủ tồn kho cho phiên bản: " + maPB + ". Còn lại: " + tongSoLuongTon);
		}

		return danhSachTonKho;
	}

	/**
	 * Trừ tồn kho và ghi nhận số lượng đã trừ từ từng bản ghi tồn kho.
	 *
	 * Chỉ gọi trong transaction đặt hàng.
	 */
	private List<PhanBoTonKho> truTonKho(List<TonKho> danhSachTonKho, Integer soLuongDat) {

		if (danhSachTonKho == null || soLuongDat == null || soLuongDat <= 0) {

			throw new IllegalArgumentException("Thông tin trừ tồn kho không hợp lệ");
		}

		List<PhanBoTonKho> danhSachPhanBo = new ArrayList<>();

		int soLuongConPhaiTru = soLuongDat;

		for (TonKho tonKho : danhSachTonKho) {

			if (soLuongConPhaiTru == 0) {
				break;
			}

			int soLuongHienTai = tonKho.getSoLuongTon();

			int soLuongTru = Math.min(soLuongHienTai, soLuongConPhaiTru);

			// Bỏ qua kho không còn sản phẩm.
			if (soLuongTru <= 0) {
				continue;
			}

			// Cập nhật số lượng tồn kho.
			tonKho.setSoLuongTon(soLuongHienTai - soLuongTru);

			tonKhoRepository.save(tonKho);

			// Ghi nhận thông tin phân bổ.
			PhanBoTonKho phanBo = new PhanBoTonKho();

			phanBo.setTonKho(tonKho);
			phanBo.setSoLuong(soLuongTru);

			danhSachPhanBo.add(phanBo);

			soLuongConPhaiTru -= soLuongTru;
		}

		if (soLuongConPhaiTru > 0) {
			throw new IllegalStateException("Không thể trừ đủ số lượng tồn kho");
		}

		return danhSachPhanBo;
	}

	/**
	 * Khởi tạo đơn hàng COD với trạng thái Chờ xác nhận. Chưa lưu đơn hàng vào
	 * MySQL.
	 */
	private DonHang taoDonHang(DatHangRequestDTO request, KhachHang khachHang, BigDecimal tongTien) {

		// Lấy trạng thái đơn hàng từ MySQL.
		TrangThaiDonHang trangThai = trangThaiDonHangRepository.findByTenTrangThai("Chờ xác nhận")
				.orElseThrow(() -> new IllegalStateException("Không tìm thấy trạng thái Chờ xác nhận"));

		DonHang donHang = new DonHang();

		// Liên kết đơn hàng với khách hàng đã xác thực.
		donHang.setKhachHang(khachHang);
		donHang.setTrangThaiDonHang(trangThai);

		// Lưu thông tin người nhận tại thời điểm đặt hàng.
		donHang.setHoTenNguoiNhan(request.getHoTenNguoiNhan().trim());

		donHang.setSoDienThoaiNguoiNhan(request.getSoDienThoaiNguoiNhan().trim());

		// Lưu địa chỉ giao hàng.
		donHang.setTinhThanh(request.getTinhThanh().trim());

		donHang.setQuanHuyen("OLD".equals(request.getLoaiDiaChi()) ? request.getQuanHuyen().trim() : null);

		donHang.setPhuongXa(request.getPhuongXa().trim());
		donHang.setDiaChiChiTiet(request.getDiaChiChiTiet().trim());

		// Lưu tổng tiền do Backend tính toán.
		donHang.setTongTien(tongTien);

		// Thời điểm khách hàng đặt hàng.
		donHang.setNgayDat(LocalDateTime.now());

		return donHang;
	}

	/**
	 * Lưu chi tiết sản phẩm thuộc đơn hàng COD. Trả về chi tiết đơn hàng đã được
	 * lưu để liên kết với thông tin phân bổ tồn kho.
	 */
	private ChiTietDonHang luuChiTietDonHang(DonHang donHang, PhienBan phienBan, Integer soLuong, BigDecimal donGia) {

		if (donHang == null || donHang.getMaDH() == null || phienBan == null || soLuong == null || soLuong <= 0
				|| donGia == null || donGia.compareTo(BigDecimal.ZERO) < 0) {

			throw new IllegalArgumentException("Thông tin chi tiết đơn hàng không hợp lệ");
		}

		ChiTietDonHang chiTiet = new ChiTietDonHang();

		// Liên kết với đơn hàng.
		chiTiet.setDonHang(donHang);

		// Phiên bản sản phẩm.
		chiTiet.setPhienBan(phienBan);

		// Số lượng mua.
		chiTiet.setSoLuong(soLuong);

		// Đơn giá tại thời điểm đặt hàng.
		chiTiet.setDonGia(donGia);

		// Tính thành tiền.
		BigDecimal thanhTien = donGia.multiply(BigDecimal.valueOf(soLuong));

		chiTiet.setThanhTien(thanhTien);

		// Lưu và trả về chi tiết đơn hàng.
		return chiTietDonHangRepository.save(chiTiet);
	}

	/**
	 * Lưu thông tin thanh toán COD cho đơn hàng. Khách hàng chỉ thanh toán khi nhận
	 * hàng.
	 */
	private void luuThanhToanCOD(DonHang donHang, BigDecimal tongTien) {

		if (donHang == null || donHang.getMaDH() == null || tongTien == null
				|| tongTien.compareTo(BigDecimal.ZERO) <= 0) {

			throw new IllegalArgumentException("Thông tin thanh toán COD không hợp lệ");
		}

		ThanhToan thanhToan = new ThanhToan();

		// Liên kết thanh toán với đơn hàng đã lưu.
		thanhToan.setDonHang(donHang);

		// Phương thức thanh toán khi nhận hàng.
		thanhToan.setPhuongThuc("COD");

		// Số tiền khách hàng cần thanh toán.
		thanhToan.setSoTien(tongTien);

		// Đơn hàng mới chưa được thanh toán.
		thanhToan.setTrangThai("CHUA_THANH_TOAN");

		// Chưa ghi nhận thời điểm thanh toán.
		thanhToan.setNgayThanhToan(null);

		// Lưu thông tin thanh toán vào MySQL.
		thanhToanRepository.save(thanhToan);
	}

}
