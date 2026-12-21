package com.phoneshop.service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.CapNhatNhanVienRequestDTO;
import com.phoneshop.dto.CapNhatTrangThaiNhanVienRequestDTO;
import com.phoneshop.dto.NhanVienResponseDTO;
import com.phoneshop.dto.TaoNhanVienRequestDTO;
import com.phoneshop.entity.NhanVien;
import com.phoneshop.entity.VaiTro;
import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.NhanVienRepository;
import com.phoneshop.repository.VaiTroRepository;
import com.phoneshop.service.CognitoAdminService.TaiKhoanCognitoMoi;

/**
 * Service quản lý nhân viên dành cho ADMIN. Đồng bộ thông tin giữa MySQL và AWS
 * Cognito.
 */
@Service
public class AdminNhanVienService {

	private static final Logger logger = LoggerFactory.getLogger(AdminNhanVienService.class);

	private static final String STAFF = "STAFF";

	private final NhanVienRepository nhanVienRepository;

	private final KhachHangRepository khachHangRepository;

	private final VaiTroRepository vaiTroRepository;

	private final CognitoAdminService cognitoAdminService;

	private final PasswordEncoder passwordEncoder;

	private final TransactionTemplate giaoDichGhi;

	// Constructor Injection.
	public AdminNhanVienService(NhanVienRepository nhanVienRepository, KhachHangRepository khachHangRepository,
			VaiTroRepository vaiTroRepository, CognitoAdminService cognitoAdminService, PasswordEncoder passwordEncoder,
			PlatformTransactionManager transactionManager) {

		this.nhanVienRepository = nhanVienRepository;
		this.khachHangRepository = khachHangRepository;
		this.vaiTroRepository = vaiTroRepository;
		this.cognitoAdminService = cognitoAdminService;
		this.passwordEncoder = passwordEncoder;

		this.giaoDichGhi = new TransactionTemplate(transactionManager);

		this.giaoDichGhi.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

		this.giaoDichGhi.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
	}

	// ==================== KẾT QUẢ NGHIỆP VỤ ====================

	public record KetQuaTaoNhanVien(NhanVienResponseDTO nhanVien, boolean daGuiLoiMoi, String thongBao) {
	}

	public record KetQuaCapNhatTrangThai(NhanVienResponseDTO nhanVien, boolean daDongBoCognito, String thongBao) {
	}

	// ==================== DANH SÁCH NHÂN VIÊN ====================

	@Transactional(readOnly = true)
	public Page<NhanVienResponseDTO> layDanhSachNhanVien(String keyword, Boolean trangThai, int page, int size) {

		kiemTraPhanTrang(page, size);

		keyword = chuanHoaChuoi(keyword);

		// Sắp xếp mã nhân viên giảm dần.
		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maNhanVien"));

		return nhanVienRepository.timKiemNhanVienQuanLy(keyword, trangThai, pageable).map(this::chuyenSangDTO);
	}

	// ==================== CHI TIẾT NHÂN VIÊN ====================

	@Transactional(readOnly = true)
	public NhanVienResponseDTO layChiTietNhanVien(Integer maNhanVien) {

		kiemTraMaNhanVien(maNhanVien);

		NhanVien nhanVien = nhanVienRepository.timNhanVienStaffTheoMa(maNhanVien)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên"));

		return chuyenSangDTO(nhanVien);
	}

	// ==================== TẠO NHÂN VIÊN ====================

	public KetQuaTaoNhanVien taoNhanVien(TaoNhanVienRequestDTO request) {

		if (request == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin nhân viên không được để trống");
		}

		kiemTraThongTinCaNhan(request.getHoTen(), request.getNgaySinh(), request.getGioiTinh(),
				request.getDuongDanAnh());

		if (request.getEmail() == null || request.getEmail().isBlank() || request.getEmail().trim().length() > 100) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email không hợp lệ");
		}

		String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

		// Kiểm tra email trong cả bảng nhân viên và khách hàng.
		kiemTraEmailDaTonTai(email);

		// Kiểm tra vai trò STAFF đã tồn tại trong MySQL.
		layVaiTroStaff();

		// Tạo tài khoản Cognito nhưng chưa gửi email mời.
		TaiKhoanCognitoMoi taiKhoanCognito = cognitoAdminService.taoTaiKhoanNhanVien(email, request.getHoTen());

		NhanVienResponseDTO ketQua;

		try {

			// Thực hiện giao dịch lưu nhân viên vào MySQL.
			ketQua = Objects.requireNonNull(giaoDichGhi.execute(status -> {

				// Kiểm tra lại email trước khi lưu.
				kiemTraEmailDaTonTai(email);

				VaiTro vaiTro = layVaiTroStaff();

				NhanVien nhanVien = new NhanVien();

				nhanVien.setHoTen(request.getHoTen().trim());

				nhanVien.setNgaySinh(request.getNgaySinh());

				nhanVien.setGioiTinh(chuanHoaChuoi(request.getGioiTinh()));

				nhanVien.setEmail(email);

				nhanVien.setCognitoSub(taiKhoanCognito.cognitoSub());

				/*
				 * Cột MatKhau trong MySQL hiện là NOT NULL. Lưu một giá trị BCrypt ngẫu nhiên,
				 * không cung cấp giá trị này cho người dùng.
				 *
				 * Nhân viên đăng nhập bằng AWS Cognito.
				 */
				nhanVien.setMatKhau(passwordEncoder.encode(UUID.randomUUID().toString()));

				nhanVien.setDuongDanAnh(chuanHoaChuoi(request.getDuongDanAnh()));

				// Nhân viên mới mặc định hoạt động.
				nhanVien.setTrangThai(true);

				// Backend tự gán STAFF.
				nhanVien.setVaiTro(vaiTro);

				NhanVien nhanVienDaLuu = nhanVienRepository.saveAndFlush(nhanVien);

				return chuyenSangDTO(nhanVienDaLuu);
			}));

		} catch (RuntimeException e) {

			// Lưu MySQL thất bại, kiểm tra trước khi dọn Cognito.
			donDepTaiKhoanCognito(taiKhoanCognito);

			throw e;
		}

		// MySQL đã commit thành công mới gửi email mời.
		try {

			cognitoAdminService.guiLoiMoiNhanVien(taiKhoanCognito.cognitoSub(), email);

			return new KetQuaTaoNhanVien(ketQua, true, "Tạo nhân viên và gửi lời mời thành công");

		} catch (RuntimeException e) {

			/*
			 * Nhân viên đã tồn tại trong MySQL và Cognito. Không xóa tài khoản chỉ vì gửi
			 * email thất bại.
			 */
			logger.warn("Đã tạo nhân viên nhưng chưa gửi được lời mời");

			return new KetQuaTaoNhanVien(ketQua, false, "Đã tạo nhân viên nhưng chưa gửi được email mời");
		}
	}

	// ==================== CẬP NHẬT NHÂN VIÊN ====================

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public NhanVienResponseDTO capNhatNhanVien(Integer maNhanVien, CapNhatNhanVienRequestDTO request) {

		kiemTraMaNhanVien(maNhanVien);

		if (request == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin cập nhật không được để trống");
		}

		kiemTraThongTinCaNhan(request.getHoTen(), request.getNgaySinh(), request.getGioiTinh(),
				request.getDuongDanAnh());

		// Khóa bản ghi trước khi cập nhật.
		NhanVien nhanVien = khoaNhanVien(maNhanVien);

		nhanVien.setHoTen(request.getHoTen().trim());

		nhanVien.setNgaySinh(request.getNgaySinh());

		nhanVien.setGioiTinh(chuanHoaChuoi(request.getGioiTinh()));

		nhanVien.setDuongDanAnh(chuanHoaChuoi(request.getDuongDanAnh()));

		/*
		 * Không thay đổi email, CognitoSub, mật khẩu, vai trò hoặc trạng thái trong API
		 * này.
		 */

		return chuyenSangDTO(nhanVienRepository.saveAndFlush(nhanVien));
	}

	// ==================== KHÓA VÀ MỞ KHÓA ====================

	public KetQuaCapNhatTrangThai capNhatTrangThaiNhanVien(Integer maNhanVien,
			CapNhatTrangThaiNhanVienRequestDTO request) {

		kiemTraMaNhanVien(maNhanVien);

		if (request == null || request.getTrangThai() == null || request.getTrangThaiHienTai() == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin trạng thái không hợp lệ");
		}

		return Objects.requireNonNull(giaoDichGhi.execute(status -> {

			// Khóa bản ghi để tránh cập nhật đồng thời.
			NhanVien nhanVien = khoaNhanVien(maNhanVien);

			// Kiểm tra trạng thái từ Frontend.
			if (!Objects.equals(nhanVien.getTrangThai(), request.getTrangThaiHienTai())) {

				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Trạng thái nhân viên đã thay đổi. " + "Vui lòng tải lại dữ liệu");
			}

			boolean trangThaiMoi = request.getTrangThai();

			// ==================== KHÓA TÀI KHOẢN ====================

			if (!trangThaiMoi) {

				// Ưu tiên ghi nhận trạng thái bị khóa trong MySQL.
				nhanVien.setTrangThai(false);

				nhanVienRepository.saveAndFlush(nhanVien);

				try {

					// Đồng bộ khóa tài khoản trên Cognito.
					cognitoAdminService.capNhatTrangThaiNhanVien(nhanVien.getCognitoSub(), nhanVien.getEmail(), false);

					return new KetQuaCapNhatTrangThai(chuyenSangDTO(nhanVien), true, "Khóa tài khoản thành công");

				} catch (ResponseStatusException e) {

					/*
					 * Giữ trạng thái khóa trong MySQL nếu Cognito chưa đồng bộ thành công.
					 */
					logger.warn("Nhân viên đã bị khóa trong MySQL " + "nhưng chưa đồng bộ Cognito");

					return new KetQuaCapNhatTrangThai(chuyenSangDTO(nhanVien), false,
							"Đã khóa trong MySQL. " + "Cần thử đồng bộ Cognito lại");
				}
			}

			// ==================== MỞ KHÓA TÀI KHOẢN ====================

			/*
			 * Phải mở khóa Cognito thành công trước khi kích hoạt lại trong MySQL.
			 */
			cognitoAdminService.capNhatTrangThaiNhanVien(nhanVien.getCognitoSub(), nhanVien.getEmail(), true);

			nhanVien.setTrangThai(true);

			nhanVienRepository.saveAndFlush(nhanVien);

			return new KetQuaCapNhatTrangThai(chuyenSangDTO(nhanVien), true, "Mở khóa tài khoản thành công");
		}));
	}

	// ==================== KIỂM TRA EMAIL ====================

	private void kiemTraEmailDaTonTai(String email) {

		if (nhanVienRepository.existsByEmail(email) || khachHangRepository.existsByEmail(email)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Email đã được sử dụng");
		}
	}

	// ==================== LẤY VAI TRÒ STAFF ====================

	private VaiTro layVaiTroStaff() {

		VaiTro vaiTro = vaiTroRepository.findByTenVaiTro(STAFF);

		if (vaiTro == null) {

			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Không tìm thấy vai trò STAFF");
		}

		return vaiTro;
	}

	// ==================== DỌN TÀI KHOẢN KHI LƯU THẤT BẠI ====================

	private void donDepTaiKhoanCognito(TaiKhoanCognitoMoi taiKhoan) {

		try {

			String cognitoSub = taiKhoan.cognitoSub();

			// Kiểm tra tài khoản đã được lưu hay liên kết chưa.
			boolean daTonTaiTrongMySQL = nhanVienRepository.findByCognitoSub(cognitoSub).isPresent()

					|| khachHangRepository.findByCognitoSub(cognitoSub).isPresent();

			if (!daTonTaiTrongMySQL) {

				cognitoAdminService.xoaTaiKhoanVuaTao(taiKhoan);

			} else {

				logger.warn("Tài khoản đã tồn tại trong MySQL. " + "Không thực hiện xóa Cognito");
			}

		} catch (RuntimeException e) {

			logger.error("Không thể xác minh hoặc dọn tài khoản Cognito. " + "Cần đối soát thủ công");
		}
	}

	// ==================== KHÓA BẢN GHI ====================

	private NhanVien khoaNhanVien(Integer maNhanVien) {

		return nhanVienRepository.findByMaNhanVienForUpdate(maNhanVien)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên"));
	}

	// ==================== KIỂM TRA DỮ LIỆU ====================

	private void kiemTraMaNhanVien(Integer maNhanVien) {

		if (maNhanVien == null || maNhanVien <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã nhân viên phải lớn hơn 0");
		}
	}

	private void kiemTraPhanTrang(int page, int size) {

		if (page < 0 || size < 1 || size > 100) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin phân trang không hợp lệ");
		}
	}

	private void kiemTraThongTinCaNhan(String hoTen, LocalDate ngaySinh, String gioiTinh, String duongDanAnh) {

		if (hoTen == null || hoTen.isBlank() || hoTen.trim().length() > 100) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Họ tên không hợp lệ");
		}

		if (ngaySinh == null || !ngaySinh.isBefore(LocalDate.now())) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày sinh không hợp lệ");
		}

		if (gioiTinh != null && gioiTinh.length() > 20) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giới tính vượt quá 20 ký tự");
		}

		if (duongDanAnh != null && duongDanAnh.length() > 255) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đường dẫn ảnh vượt quá 255 ký tự");
		}
	}

	// ==================== CHUẨN HÓA CHUỖI ====================

	private String chuanHoaChuoi(String giaTri) {

		if (giaTri == null || giaTri.isBlank()) {
			return null;
		}

		return giaTri.trim();
	}

	// ==================== ENTITY SANG DTO ====================

	private NhanVienResponseDTO chuyenSangDTO(NhanVien nhanVien) {

		NhanVienResponseDTO dto = new NhanVienResponseDTO();

		dto.setMaNhanVien(nhanVien.getMaNhanVien());

		dto.setHoTen(nhanVien.getHoTen());

		dto.setNgaySinh(nhanVien.getNgaySinh());

		dto.setGioiTinh(nhanVien.getGioiTinh());

		dto.setEmail(nhanVien.getEmail());

		dto.setDuongDanAnh(nhanVien.getDuongDanAnh());

		dto.setTrangThai(nhanVien.getTrangThai());

		dto.setMaVaiTro(nhanVien.getVaiTro().getMaVaiTro());

		dto.setTenVaiTro(nhanVien.getVaiTro().getTenVaiTro());

		return dto;
	}
}