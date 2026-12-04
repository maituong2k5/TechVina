package com.phoneshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.DanhMucRequestDTO;
import com.phoneshop.dto.DanhMucResponseDTO;
import com.phoneshop.entity.DanhMuc;
import com.phoneshop.repository.DanhMucRepository;

@Service
@Transactional
public class AdminDanhMucService {

	private final DanhMucRepository danhMucRepository;

	public AdminDanhMucService(DanhMucRepository danhMucRepository) {
		this.danhMucRepository = danhMucRepository;
	}

	// 1. Lấy tất cả danh mục
	public List<DanhMucResponseDTO> layTatCaDanhMuc() {
		return danhMucRepository.findAllByOrderByThuTuHienThiAsc().stream().map(this::chuyenSangDTO).toList();
	}

	// 2. Lấy chi tiết danh mục
	public DanhMucResponseDTO layChiTietDanhMuc(Integer id) {
		DanhMuc danhMuc = timDanhMucTheoId(id);
		return chuyenSangDTO(danhMuc);
	}

	// 3. Tìm kiếm danh mục theo tên
	public List<DanhMucResponseDTO> timKiemDanhMuc(String tuKhoa) {
		return danhMucRepository.findByTenDanhMucContainingIgnoreCase(tuKhoa).stream().map(this::chuyenSangDTO)
				.toList();
	}

	// 4. Thêm danh mục
	public DanhMucResponseDTO themDanhMuc(DanhMucRequestDTO request) {

		kiemTraDuLieu(request);

		String ten = request.getTenDanhMuc().trim();

		if (danhMucRepository.existsByTenDanhMucIgnoreCase(ten)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại");
		}

		DanhMuc danhMuc = new DanhMuc();

		danhMuc.setTenDanhMuc(ten);
		danhMuc.setDuongDanAnh(request.getDuongDanAnh());

		danhMuc.setThuTuHienThi(request.getThuTuHienThi() != null ? request.getThuTuHienThi() : 0);

		danhMuc.setTrangThai(request.getTrangThai() != null ? request.getTrangThai() : true);

		return chuyenSangDTO(danhMucRepository.save(danhMuc));
	}

	// 5. Cập nhật danh mục
	public DanhMucResponseDTO capNhatDanhMuc(Integer id, DanhMucRequestDTO request) {

		DanhMuc danhMuc = timDanhMucTheoId(id);

		kiemTraDuLieu(request);

		String ten = request.getTenDanhMuc().trim();

		if (danhMucRepository.existsByTenDanhMucIgnoreCaseAndMaDanhMucNot(ten, id)) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại");
		}

		danhMuc.setTenDanhMuc(ten);
		danhMuc.setDuongDanAnh(request.getDuongDanAnh());

		if (request.getThuTuHienThi() != null) {
			danhMuc.setThuTuHienThi(request.getThuTuHienThi());
		}

		if (request.getTrangThai() != null) {
			danhMuc.setTrangThai(request.getTrangThai());
		}

		return chuyenSangDTO(danhMucRepository.save(danhMuc));
	}

	// 6. Ẩn danh mục (xóa mềm)
	public void xoaDanhMuc(Integer id) {

		DanhMuc danhMuc = timDanhMucTheoId(id);

		danhMuc.setTrangThai(false);

		danhMucRepository.save(danhMuc);
	}

	// 7. Thay đổi trạng thái danh mục
	public DanhMucResponseDTO capNhatTrangThai(Integer id, Boolean trangThai) {

		if (trangThai == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không được để trống");
		}

		DanhMuc danhMuc = timDanhMucTheoId(id);

		danhMuc.setTrangThai(trangThai);

		return chuyenSangDTO(danhMucRepository.save(danhMuc));
	}

	// Tìm danh mục theo ID
	private DanhMuc timDanhMucTheoId(Integer id) {

		return danhMucRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"));
	}

	// Kiểm tra dữ liệu đầu vào
	private void kiemTraDuLieu(DanhMucRequestDTO request) {

		if (request.getTenDanhMuc() == null || request.getTenDanhMuc().trim().isEmpty()) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên danh mục không được để trống");
		}

		if (request.getTenDanhMuc().trim().length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên danh mục không được vượt quá 100 ký tự");
		}

		if (request.getDuongDanAnh() != null && request.getDuongDanAnh().length() > 255) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đường dẫn ảnh không được vượt quá 255 ký tự");
		}

		if (request.getThuTuHienThi() != null && request.getThuTuHienThi() < 0) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thứ tự hiển thị không được nhỏ hơn 0");
		}
	}

	// Chuyển Entity sang ResponseDTO
	private DanhMucResponseDTO chuyenSangDTO(DanhMuc danhMuc) {

		DanhMucResponseDTO dto = new DanhMucResponseDTO();

		dto.setMaDanhMuc(danhMuc.getMaDanhMuc());
		dto.setTenDanhMuc(danhMuc.getTenDanhMuc());
		dto.setDuongDanAnh(danhMuc.getDuongDanAnh());
		dto.setThuTuHienThi(danhMuc.getThuTuHienThi());
		dto.setTrangThai(danhMuc.getTrangThai());

		return dto;
	}
}