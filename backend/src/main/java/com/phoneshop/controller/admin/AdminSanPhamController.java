
package com.phoneshop.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.phoneshop.dto.SanPhamRequestDTO;
import com.phoneshop.dto.SanPhamResponseDTO;
import com.phoneshop.service.AdminSanPhamService;

@RestController
@RequestMapping("/api/nhan-vien/products")
public class AdminSanPhamController {

	private final AdminSanPhamService sanPhamService;

	public AdminSanPhamController(AdminSanPhamService sanPhamService) {

		this.sanPhamService = sanPhamService;
	}

	// 1. Lấy danh sách, tìm kiếm và lọc sản phẩm
	@GetMapping
	public ResponseEntity<PagedModel<SanPhamResponseDTO>> layDanhSachSanPham(

			@RequestParam(name = "keyword", required = false) String keyword,

			@RequestParam(name = "maDanhMuc", required = false) Integer maDanhMuc,

			@RequestParam(name = "maHang", required = false) Integer maHang,

			@RequestParam(name = "trangThai", required = false) Boolean trangThai,

			@RequestParam(name = "page", defaultValue = "0") int page,

			@RequestParam(name = "size", defaultValue = "20") int size) {

		Page<SanPhamResponseDTO> result = sanPhamService.layDanhSachSanPham(keyword, maDanhMuc, maHang, trangThai, page,
				size);

		return ResponseEntity.ok(new PagedModel<>(result));
	}

	// 2. Lấy chi tiết sản phẩm
	@GetMapping("/{id}")
	public ResponseEntity<SanPhamResponseDTO> layChiTietSanPham(@PathVariable("id") Integer id) {

		return ResponseEntity.ok(sanPhamService.layChiTietSanPham(id));
	}

	// 3. Thêm sản phẩm mới
	@PostMapping
	public ResponseEntity<SanPhamResponseDTO> themSanPham(@RequestBody SanPhamRequestDTO request) {

		SanPhamResponseDTO result = sanPhamService.themSanPham(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(result);
	}

	// 4. Cập nhật sản phẩm
	@PutMapping("/{id}")
	public ResponseEntity<SanPhamResponseDTO> capNhatSanPham(@PathVariable("id") Integer id,
			@RequestBody SanPhamRequestDTO request) {

		return ResponseEntity.ok(sanPhamService.capNhatSanPham(id, request));
	}

	// 5. Xóa mềm sản phẩm
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> xoaSanPham(@PathVariable("id") Integer id) {

		sanPhamService.xoaSanPham(id);

		return ResponseEntity.noContent().build();
	}

	// 6. Cập nhật trạng thái kinh doanh
	@PatchMapping("/{id}/status")
	public ResponseEntity<SanPhamResponseDTO> capNhatTrangThai(@PathVariable("id") Integer id,
			@RequestParam("trangThai") Boolean trangThai) {

		return ResponseEntity.ok(sanPhamService.capNhatTrangThai(id, trangThai));
	}

    public record NgayLenKeRequest(
            @com.fasterxml.jackson.annotation.JsonProperty(value = "ngayLenKe", required = true) String ngayLenKe) {}

    @PatchMapping("/{id}/release-date")
    public SanPhamResponseDTO capNhatNgayLenKe(@PathVariable Integer id, @RequestBody NgayLenKeRequest body) {
        return sanPhamService.capNhatNgayLenKe(id, body.ngayLenKe());
    }
}