
package com.phoneshop.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.dto.ChiTietDatHangRequestDTO;
import com.phoneshop.dto.DatHangRequestDTO;
import com.phoneshop.entity.KhachHang;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.repository.ChiTietDonHangRepository;
import com.phoneshop.repository.DonHangRepository;
import com.phoneshop.repository.KhachHangRepository;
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

	public DonHangService(KhachHangRepository khachHangRepository, PhienBanRepository phienBanRepository,
			TonKhoRepository tonKhoRepository, DonHangRepository donHangRepository,
			ChiTietDonHangRepository chiTietDonHangRepository, ThanhToanRepository thanhToanRepository,
			TrangThaiDonHangRepository trangThaiDonHangRepository, GiaBanService giaBanService) {

		this.khachHangRepository = khachHangRepository;
		this.phienBanRepository = phienBanRepository;
		this.tonKhoRepository = tonKhoRepository;
		this.donHangRepository = donHangRepository;
		this.chiTietDonHangRepository = chiTietDonHangRepository;
		this.thanhToanRepository = thanhToanRepository;
		this.trangThaiDonHangRepository = trangThaiDonHangRepository;
		this.giaBanService = giaBanService;
	}

	/**
	 * Xử lý yêu cầu đặt hàng COD. Xác định khách hàng từ Cognito Sub đã xác thực.
	 */
	@Transactional
	public void datHang(DatHangRequestDTO request, String cognitoSub) {

		// Kiểm tra thông tin đặt hàng.
		kiemTraDuLieuDatHang(request);

		// Xác định khách hàng đang hoạt động.
		KhachHang khachHang = layKhachHangHienTai(cognitoSub);

		// Kiểm tra tất cả phiên bản sản phẩm trong đơn hàng.
		for (ChiTietDatHangRequestDTO item : request.getDanhSachSanPham()) {

			PhienBan phienBan = layPhienBan(item.getMaPB());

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

			if (giaSauGiam == null || giaSauGiam.compareTo(BigDecimal.ZERO) < 0 || giaSauGiam.compareTo(giaGoc) > 0) {
				throw new IllegalStateException("Giá bán sau khuyến mãi không hợp lệ: " + item.getMaPB());
			}

		}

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

		if (request.getTinhThanh() == null || request.getTinhThanh().isBlank() || request.getQuanHuyen() == null
				|| request.getQuanHuyen().isBlank() || request.getPhuongXa() == null || request.getPhuongXa().isBlank()
				|| request.getDiaChiChiTiet() == null || request.getDiaChiChiTiet().isBlank()) {
			throw new IllegalArgumentException("Vui lòng nhập đầy đủ địa chỉ giao hàng");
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

}
