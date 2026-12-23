package com.phoneshop.controller.orders;

import java.util.*;
import com.phoneshop.service.OnlinePaymentService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OnlinePaymentController {
    private final OnlinePaymentService payments;
    public OnlinePaymentController(OnlinePaymentService payments) { this.payments=payments; }

    @GetMapping("/api/thanh-toan/methods")
    public Map<String,Boolean> methods() { return payments.methods(); }

    @GetMapping("/api/thanh-toan/orders/{id}")
    public Map<String,Object> details(@PathVariable int id,@AuthenticationPrincipal Jwt jwt) {
        return payments.details(id,jwt.getSubject());
    }

    @GetMapping("/api/nhan-vien/chuyen-khoan")
    public List<OnlinePaymentService.Pending> pending() { return payments.pending(); }

    @PostMapping("/api/nhan-vien/chuyen-khoan/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable int id,@RequestBody OnlinePaymentService.Receipt receipt,
                        @AuthenticationPrincipal Jwt jwt) {
        try { payments.confirm(id,receipt,jwt.getSubject()); }
        catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Mã giao dịch ngân hàng đã được sử dụng.");
        }
    }
}