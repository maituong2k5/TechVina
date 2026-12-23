package com.phoneshop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.phoneshop.config.RoleConfig;
import com.phoneshop.repository.KhachHangRepository;
import com.phoneshop.repository.NhanVienRepository;

@Service
public class LocalAccountAccessService {
    private final KhachHangRepository customers;
    private final NhanVienRepository employees;

    public LocalAccountAccessService(KhachHangRepository customers, NhanVienRepository employees) {
        this.customers = customers;
        this.employees = employees;
    }

    @Transactional(readOnly = true)
    public boolean choPhepXacThuc(Integer id, String email, String role) {
        if (id == null || id <= 0 || email == null || email.isBlank()) {
            return false;
        }
        if (RoleConfig.CUSTOMER.equals(role)) {
            return customers.findById(id)
                    .filter(c -> Boolean.TRUE.equals(c.getTrangThai()) && email.equals(c.getEmail()))
                    .map(c -> c.getVaiTro())
                    .filter(r -> role.equals(r.getTenVaiTro())).isPresent();
        }
        if (RoleConfig.ADMIN.equals(role) || RoleConfig.STAFF.equals(role)) {
            return employees.findById(id)
                    .filter(e -> Boolean.TRUE.equals(e.getTrangThai()) && email.equals(e.getEmail()))
                    .map(e -> e.getVaiTro())
                    .filter(r -> role.equals(r.getTenVaiTro())).isPresent();
        }
        return false;
    }
}
