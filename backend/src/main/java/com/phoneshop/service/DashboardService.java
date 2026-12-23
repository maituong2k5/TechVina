package com.phoneshop.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.CanhBaoTonKhoDTO;
import com.phoneshop.dto.DashboardSummaryDTO;
import com.phoneshop.dto.DoanhThuTheoNgayDTO;
import com.phoneshop.dto.SanPhamBanChayDTO;
import com.phoneshop.dto.ThongKeTrangThaiDonHangDTO;
import com.phoneshop.repository.DashboardRepository;

/**
 * Service xử lý thống kê Dashboard dành cho ADMIN và STAFF.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

	// Các trạng thái đã quy định trong bước 8.
	private static final int DA_GIAO = 5;
	private static final int DA_HUY = 6;

	// Ngưỡng tồn kho thấp mặc định.
	private static final int NGUONG_TON_THAP_MAC_DINH = 5;

	private final DashboardRepository dashboardRepository;

	// Constructor injection.
	public DashboardService(DashboardRepository dashboardRepository) {

		this.dashboardRepository = dashboardRepository;
	}

	/**
	 * Khoảng thời gian thống kê.
	 *
	 * denThoiDiem là thời điểm kết thúc loại trừ.
	 */
	private record KhoangThoiGian(LocalDate tuNgay, LocalDate denNgay, LocalDateTime tuThoiDiem,
			LocalDateTime denThoiDiem) {
	}

	// ==================== THỐNG KÊ TỔNG QUAN ====================

	public DashboardSummaryDTO layThongKeTongQuan(LocalDate tuNgay, LocalDate denNgay, Integer nguongTonThap) {

		KhoangThoiGian khoang = xacDinhKhoangThoiGian(tuNgay, denNgay);

		int nguong = kiemTraNguongTonThap(nguongTonThap);

		// Tính tổng doanh thu.
		BigDecimal doanhThu = dashboardRepository.tinhTongDoanhThu(khoang.tuThoiDiem(), khoang.denThoiDiem());

		if (doanhThu == null) {
			doanhThu = BigDecimal.ZERO;
		}

		// Thống kê đơn hàng theo từng trạng thái.
		List<ThongKeTrangThaiDonHangDTO> danhSachTrangThai = dashboardRepository
				.thongKeTrangThaiDonHang(khoang.tuThoiDiem(), khoang.denThoiDiem());

		long tongDonHang = danhSachTrangThai.stream().mapToLong(ThongKeTrangThaiDonHangDTO::soLuong).sum();

		long donHangDaGiao = danhSachTrangThai.stream().filter(dto -> dto.maTrangThai() == DA_GIAO)
				.mapToLong(ThongKeTrangThaiDonHangDTO::soLuong).sum();

		long donHangDaHuy = danhSachTrangThai.stream().filter(dto -> dto.maTrangThai() == DA_HUY)
				.mapToLong(ThongKeTrangThaiDonHangDTO::soLuong).sum();

		// Trả về toàn bộ thống kê tổng quan.
		return new DashboardSummaryDTO(khoang.tuNgay(), khoang.denNgay(), doanhThu, tongDonHang, donHangDaGiao,
				donHangDaHuy, dashboardRepository.demTongKhachHang(), dashboardRepository.demKhachHangHoatDong(),
				dashboardRepository.demTongSanPham(), dashboardRepository.demSanPhamHoatDong(),
				dashboardRepository.demTongPhienBan(), dashboardRepository.tinhTongTonKho(),
				dashboardRepository.demPhienBanTonThap((long) nguong), nguong);
	}

	// ==================== DOANH THU THEO NGÀY ====================

	public List<DoanhThuTheoNgayDTO> layDoanhThuTheoNgay(LocalDate tuNgay, LocalDate denNgay) {

		KhoangThoiGian khoang = xacDinhKhoangThoiGian(tuNgay, denNgay);

		List<DoanhThuTheoNgayDTO> danhSachDoanhThu = dashboardRepository.thongKeDoanhThuTheoNgay(khoang.tuThoiDiem(),
				khoang.denThoiDiem());

		// Ánh xạ dữ liệu doanh thu theo ngày.
		Map<LocalDate, DoanhThuTheoNgayDTO> doanhThuMap = new HashMap<>();

		for (DoanhThuTheoNgayDTO dto : danhSachDoanhThu) {

			doanhThuMap.put(dto.ngay(), dto);
		}

		// Bổ sung các ngày không có doanh thu.
		return khoang.tuNgay().datesUntil(khoang.denNgay().plusDays(1))
				.map(ngay -> doanhThuMap.getOrDefault(ngay, new DoanhThuTheoNgayDTO(ngay, BigDecimal.ZERO, 0L)))
				.toList();
	}

	// ==================== TRẠNG THÁI ĐƠN HÀNG ====================

	public List<ThongKeTrangThaiDonHangDTO> layThongKeTrangThaiDonHang(LocalDate tuNgay, LocalDate denNgay) {

		KhoangThoiGian khoang = xacDinhKhoangThoiGian(tuNgay, denNgay);

		return dashboardRepository.thongKeTrangThaiDonHang(khoang.tuThoiDiem(), khoang.denThoiDiem());
	}

	// ==================== SẢN PHẨM BÁN CHẠY ====================

	public List<SanPhamBanChayDTO> laySanPhamBanChay(LocalDate tuNgay, LocalDate denNgay, Integer gioiHan) {

		KhoangThoiGian khoang = xacDinhKhoangThoiGian(tuNgay, denNgay);

		int limit = kiemTraGioiHan(gioiHan, 5);

		return dashboardRepository.timSanPhamBanChay(khoang.tuThoiDiem(), khoang.denThoiDiem(),
				PageRequest.of(0, limit));
	}

	// ==================== CẢNH BÁO TỒN KHO ====================

	public List<CanhBaoTonKhoDTO> layCanhBaoTonKho(Integer nguongTonThap, Integer gioiHan) {

		int nguong = kiemTraNguongTonThap(nguongTonThap);

		int limit = kiemTraGioiHan(gioiHan, 10);

		return dashboardRepository.layDanhSachCanhBaoTonKho((long) nguong, PageRequest.of(0, limit));
	}

	// ==================== KIỂM TRA KHOẢNG THỜI GIAN ====================

	private KhoangThoiGian xacDinhKhoangThoiGian(LocalDate tuNgay, LocalDate denNgay) {

		LocalDate homNay = LocalDate.now();

		// Mặc định ngày kết thúc là hôm nay.
		if (denNgay == null) {

			denNgay = homNay;
		}

		// Mặc định thống kê 30 ngày.
		if (tuNgay == null) {

			tuNgay = denNgay.minusDays(29);
		}

		// Không cho phép từ ngày lớn hơn đến ngày.
		if (tuNgay.isAfter(denNgay)) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Từ ngày không được lớn hơn đến ngày");
		}

		// Không thống kê thời gian trong tương lai.
		if (denNgay.isAfter(homNay)) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày kết thúc không được lớn hơn ngày hiện tại");
		}

		// Giới hạn tối đa 366 ngày mỗi lần thống kê.
		if (ChronoUnit.DAYS.between(tuNgay, denNgay) > 365) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Khoảng thời gian thống kê tối đa là 366 ngày");
		}

		return new KhoangThoiGian(tuNgay, denNgay, tuNgay.atStartOfDay(), denNgay.plusDays(1).atStartOfDay());
	}

	// ==================== KIỂM TRA NGƯỠNG TỒN ====================

	private int kiemTraNguongTonThap(Integer nguongTonThap) {

		int nguong = nguongTonThap == null ? NGUONG_TON_THAP_MAC_DINH : nguongTonThap;

		if (nguong < 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngưỡng tồn kho không được nhỏ hơn 0");
		}

		return nguong;
	}

	// ==================== KIỂM TRA GIỚI HẠN ====================

	private int kiemTraGioiHan(Integer gioiHan, int macDinh) {

		int limit = gioiHan == null ? macDinh : gioiHan;

		if (limit < 1 || limit > 100) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giới hạn phải từ 1 đến 100");
		}

		return limit;
	}
}