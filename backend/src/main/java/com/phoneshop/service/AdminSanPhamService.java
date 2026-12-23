
package com.phoneshop.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.SanPhamRequestDTO;
import com.phoneshop.dto.SanPhamResponseDTO;
import com.phoneshop.entity.DanhMuc;
import com.phoneshop.entity.Hang;
import com.phoneshop.entity.SanPham;
import com.phoneshop.repository.DanhMucRepository;
import com.phoneshop.repository.HangRepository;
import com.phoneshop.repository.SanPhamRepository;

@Service
@Transactional
public class AdminSanPhamService {

	private final SanPhamRepository sanPhamRepository;
	private final DanhMucRepository danhMucRepository;
	private final HangRepository hangRepository;

	// Constructor Injection
	public AdminSanPhamService(SanPhamRepository sanPhamRepository, DanhMucRepository danhMucRepository,
			HangRepository hangRepository) {

		this.sanPhamRepository = sanPhamRepository;
		this.danhMucRepository = danhMucRepository;
		this.hangRepository = hangRepository;
	}

	// 1. Lấy danh sách, tìm kiếm và lọc sản phẩm
	@Transactional(readOnly = true)
	public Page<SanPhamResponseDTO> layDanhSachSanPham(String keyword, Integer maDanhMuc, Integer maHang,
			Boolean trangThai, int page, int size) {

		if (page < 0 || size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin phân trang không hợp lệ");
		}

		if (keyword != null) {
			keyword = keyword.trim();

			if (keyword.isEmpty()) {
				keyword = null;
			}
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "maSP"));

		return sanPhamRepository.timKiemSanPhamQuanLy(keyword, maDanhMuc, maHang, trangThai, pageable)
				.map(this::chuyenSangDTO);
	}

	// 2. Lấy chi tiết sản phẩm
	@Transactional(readOnly = true)
	public SanPhamResponseDTO layChiTietSanPham(Integer id) {

		SanPham sanPham = timSanPhamTheoId(id);

		return chuyenSangDTO(sanPham);
	}

	// 3. Thêm sản phẩm mới
	public SanPhamResponseDTO themSanPham(SanPhamRequestDTO request) {

		kiemTraDuLieu(request);

		String tenSP = request.getTenSP().trim();

		if (sanPhamRepository.existsByTenSPIgnoreCase(tenSP)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Tên sản phẩm đã tồn tại");
		}

		SanPham sanPham = new SanPham();

		ganDuLieuSanPham(sanPham, request);

		sanPham.setTrangThai(request.getTrangThai() != null ? request.getTrangThai() : true);

		return chuyenSangDTO(sanPhamRepository.save(sanPham));
	}

	// 4. Cập nhật sản phẩm
	public SanPhamResponseDTO capNhatSanPham(Integer id, SanPhamRequestDTO request) {

		SanPham sanPham = timSanPhamTheoId(id);

		kiemTraDuLieu(request);

		String tenSP = request.getTenSP().trim();

		if (sanPhamRepository.existsByTenSPIgnoreCaseAndMaSPNot(tenSP, id)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Tên sản phẩm đã tồn tại");
		}

		ganDuLieuSanPham(sanPham, request);

		if (request.getTrangThai() != null) {
			sanPham.setTrangThai(request.getTrangThai());
		}

		return chuyenSangDTO(sanPhamRepository.save(sanPham));
	}

	// 5. Xóa mềm sản phẩm
	public void xoaSanPham(Integer id) {

		SanPham sanPham = timSanPhamTheoId(id);

		sanPham.setTrangThai(false);

		sanPhamRepository.save(sanPham);
	}

	// 6. Thay đổi trạng thái kinh doanh
	public SanPhamResponseDTO capNhatTrangThai(Integer id, Boolean trangThai) {

		if (trangThai == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không được để trống");
		}

		SanPham sanPham = timSanPhamTheoId(id);

		sanPham.setTrangThai(trangThai);

		return chuyenSangDTO(sanPhamRepository.save(sanPham));
	}

	// ==========================================
	// CÁC PHƯƠNG THỨC HỖ TRỢ
	// ==========================================

	// Tìm sản phẩm theo ID
	private SanPham timSanPhamTheoId(Integer id) {

		return sanPhamRepository.timSanPhamChiTiet(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
	}

	// Tìm danh mục theo ID
	private DanhMuc timDanhMucTheoId(Integer id) {

		return danhMucRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"));
	}

	// Tìm hãng theo ID
	private Hang timHangTheoId(Integer id) {

		return hangRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hãng"));
	}

	// Gán dữ liệu từ RequestDTO sang Entity
	private void ganDuLieuSanPham(SanPham sanPham, SanPhamRequestDTO request) {

		DanhMuc danhMuc = timDanhMucTheoId(request.getMaDanhMuc());

		Hang hang = timHangTheoId(request.getMaHang());

		sanPham.setTenSP(request.getTenSP().trim());
		sanPham.setMaModel(request.getMaModel().trim());
		sanPham.setDanhMuc(danhMuc);
		sanPham.setHang(hang);
		sanPham.setMoTa(request.getMoTa());
        if (request.hasNgayLenKe()) {
            sanPham.setNgayLenKe(parseNgayLenKe(request.getNgayLenKe()));
        }
	}

	// Kiểm tra dữ liệu đầu vào
	private void kiemTraDuLieu(SanPhamRequestDTO request) {

		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dữ liệu sản phẩm không được để trống");
		}

		if (request.getTenSP() == null || request.getTenSP().trim().isEmpty()) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên sản phẩm không được để trống");
		}

		if (request.getTenSP().trim().length() > 50) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên sản phẩm không được vượt quá 50 ký tự");
		}

		if (request.getMaModel() == null || request.getMaModel().trim().isEmpty()) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã model không được để trống");
		}

		if (request.getMaModel().trim().length() > 30) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã model không được vượt quá 30 ký tự");
		}

		if (request.getMaDanhMuc() == null || request.getMaDanhMuc() <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã danh mục không hợp lệ");
		}

		if (request.getMaHang() == null || request.getMaHang() <= 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã hãng không hợp lệ");
		}
	}

	// Chuyển Entity sang ResponseDTO
	private SanPhamResponseDTO chuyenSangDTO(SanPham sanPham) {

		SanPhamResponseDTO dto = new SanPhamResponseDTO();

		dto.setMaSP(sanPham.getMaSP());
		dto.setTenSP(sanPham.getTenSP());
		dto.setMaModel(sanPham.getMaModel());

		dto.setMaDanhMuc(sanPham.getDanhMuc().getMaDanhMuc());

		dto.setTenDanhMuc(sanPham.getDanhMuc().getTenDanhMuc());

		dto.setMaHang(sanPham.getHang().getMaHang());

		dto.setTenHang(sanPham.getHang().getTenHang());

		dto.setMoTa(sanPham.getMoTa());
		dto.setTrangThai(sanPham.getTrangThai());
        dto.setNgayLenKe(sanPham.getNgayLenKe());

		return dto;
	}

    private static final DateTimeFormatter RELEASE_FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd'T'HH:mm[:ss]").withResolverStyle(ResolverStyle.STRICT);

    private LocalDateTime parseNgayLenKe(String text) {
        if (text == null) return null;
        try {
            LocalDateTime date = LocalDateTime.parse(text, RELEASE_FORMAT);
            if (date.getYear() >= 1000 && date.getYear() <= 9999) return date;
        } catch (DateTimeParseException ignored) {
            // Dùng cùng phản hồi cho ngày sai định dạng và ngày ngoài phạm vi MySQL DATETIME.
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Ngày lên kệ không hợp lệ. Ví dụ 2026-12-21T09:30:00");
    }

    public SanPhamResponseDTO capNhatNgayLenKe(Integer id, String ngayLenKe) {
        SanPham sanPham = timSanPhamTheoId(id);
        sanPham.setNgayLenKe(parseNgayLenKe(ngayLenKe));
        return chuyenSangDTO(sanPhamRepository.save(sanPham));
    }
}