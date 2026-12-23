package com.phoneshop.dto;

import java.time.LocalDate;

/** Chỉ cho phép cập nhật hồ sơ cá nhân. Email đăng nhập và vai trò thuộc Cognito. */
public record CustomerProfileDTO(String hoTen, String soDienThoai, LocalDate ngaySinh, String gioiTinh) {}
