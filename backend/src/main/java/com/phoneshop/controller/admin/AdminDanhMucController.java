package com.phoneshop.controller.admin;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.DanhMucRequestDTO;
import com.phoneshop.dto.DanhMucResponseDTO;
import com.phoneshop.service.AdminDanhMucService;

@RestController
@RequestMapping("/api/admin/categories")
public class AdminDanhMucController {

	private final AdminDanhMucService adminDanhMucService;

	public AdminDanhMucController(AdminDanhMucService adminDanhMucService) {
		this.adminDanhMucService = adminDanhMucService;
	}

	// 1. Lấy tất cả danh mục
	@GetMapping
	public List<DanhMucResponseDTO> layTatCaDanhMuc() {
		return adminDanhMucService.layTatCaDanhMuc();
	}

	// 2. Lấy chi tiết danh mục
	@GetMapping("/{id}")
	public DanhMucResponseDTO layChiTietDanhMuc(@PathVariable("id") Integer id) {
		return adminDanhMucService.layChiTietDanhMuc(id);
	}

	// 3. Tìm kiếm danh mục theo tên
	@GetMapping("/search")
	public List<DanhMucResponseDTO> timKiemDanhMuc(@RequestParam("keyword") String tuKhoa) {
		return adminDanhMucService.timKiemDanhMuc(tuKhoa);
	}

	// 4. Thêm danh mục mới
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public DanhMucResponseDTO themDanhMuc(@RequestBody DanhMucRequestDTO request) {
		return adminDanhMucService.themDanhMuc(request);
	}

	// 5. Cập nhật danh mục
	@PutMapping("/{id}")
	public DanhMucResponseDTO capNhatDanhMuc(@PathVariable("id") Integer id, @RequestBody DanhMucRequestDTO request) {
		return adminDanhMucService.capNhatDanhMuc(id, request);
	}

	// 6. Xóa mềm danh mục
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void xoaDanhMuc(@PathVariable("id") Integer id) {
		adminDanhMucService.xoaDanhMuc(id);
	}

	// 7. Thay đổi trạng thái danh mục
	@PatchMapping("/{id}/status")
	public DanhMucResponseDTO capNhatTrangThai(@PathVariable("id") Integer id,
			@RequestParam("trangThai") Boolean trangThai) {
		return adminDanhMucService.capNhatTrangThai(id, trangThai);
	}
}