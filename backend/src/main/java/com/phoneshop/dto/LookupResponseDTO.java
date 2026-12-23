
package com.phoneshop.dto;

/**
 * DTO dùng chung để trả về dữ liệu lựa chọn cho các chức năng quản lý sản phẩm
 * và tồn kho.
 */
public class LookupResponseDTO {

	// Mã định danh của dữ liệu.
	private Integer id;

	// Tên hiển thị trên giao diện.
	private String name;

	// Constructor mặc định.
	public LookupResponseDTO() {
	}

	// Constructor đầy đủ tham số.
	public LookupResponseDTO(Integer id, String name) {
		this.id = id;
		this.name = name;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}
}
