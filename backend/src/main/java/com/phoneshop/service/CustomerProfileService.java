package com.phoneshop.service;

import com.phoneshop.dto.CustomerProfileDTO;
import com.phoneshop.entity.KhachHang;
import com.phoneshop.repository.KhachHangRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerProfileService {
    private final KhachHangRepository customers;

    public CustomerProfileService(KhachHangRepository customers) {
        this.customers = customers;
    }

    private KhachHang owner(String sub) {
        if (sub == null || sub.isBlank()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return customers.findByCognitoSubAndTrangThai(sub, true)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private CustomerProfileDTO view(KhachHang customer) {
        return new CustomerProfileDTO(customer.getHoTen(), customer.getSoDienThoai(),
            customer.getNgaySinh(), customer.getGioiTinh());
    }

    @Transactional(readOnly = true)
    public CustomerProfileDTO read(String sub) {
        return view(owner(sub));
    }

    @Transactional
    public CustomerProfileDTO save(String sub, CustomerProfileDTO input) {
        var customer = owner(sub);
        String name = input.hoTen() == null ? "" : input.hoTen().strip();
        // Chuẩn hóa số trước khi MySQL kiểm tra ràng buộc duy nhất.
        String phone = input.soDienThoai() == null ? "" : input.soDienThoai()
            .replaceAll("[ .-]", "").replaceFirst("^\\+84", "0");
        LocalDate birth = input.ngaySinh();
        String gender = input.gioiTinh();
        if (name.isBlank() || name.length() > 30 || !phone.matches("0[35789][0-9]{8}")
                || (gender != null && !Set.of("Nam", "Nu", "Khac").contains(gender))
                || (birth != null && (birth.getYear() < 1000 ||
                    birth.isAfter(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")))))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        customer.setHoTen(name);
        customer.setSoDienThoai(phone);
        customer.setNgaySinh(birth);
        customer.setGioiTinh(gender);
        try {
            return view(customers.saveAndFlush(customer));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }
}
