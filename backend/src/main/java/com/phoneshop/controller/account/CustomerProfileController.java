package com.phoneshop.controller.account;

import com.phoneshop.dto.CustomerProfileDTO;
import com.phoneshop.service.CustomerProfileService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Không nhận mã khách hàng từ trình duyệt khi đọc hoặc sửa hồ sơ. */
@RestController
@RequestMapping("/api/khach-hang/ho-so")
public class CustomerProfileController {
    private final CustomerProfileService service;

    public CustomerProfileController(CustomerProfileService service) { this.service = service; }

    @GetMapping
    public CustomerProfileDTO read(@AuthenticationPrincipal Jwt jwt) {
        return service.read(jwt.getSubject());
    }

    @PutMapping
    public CustomerProfileDTO save(@AuthenticationPrincipal Jwt jwt, @RequestBody CustomerProfileDTO input) {
        return service.save(jwt.getSubject(), input);
    }
}
