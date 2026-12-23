package com.phoneshop.controller.orders;

import com.phoneshop.dto.TrackingDTO.*;
import com.phoneshop.service.StaffDonHangService;
import com.phoneshop.service.TrackingService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Lấy chủ đơn từ JWT. Hủy đơn dùng chung quy trình kiểm tra thanh toán và hoàn kho. */
@RestController
public class TrackingController {
    private final TrackingService service;
    private final StaffDonHangService orders;

    public TrackingController(TrackingService service, StaffDonHangService orders) {
        this.service = service;
        this.orders = orders;
    }

    @PostMapping("/api/don-hang/{id}/huy")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable int id, @AuthenticationPrincipal Jwt jwt) {
        orders.cancelByCustomer(id, jwt.getSubject());
    }

    @GetMapping("/api/don-hang/{id}/theo-doi")
    public Tracking detail(@PathVariable int id, @AuthenticationPrincipal Jwt jwt) {
        return service.detail(id, jwt.getSubject());
    }

    @PostMapping("/api/don-hang/{id}/da-nhan")
    public Tracking receive(@PathVariable int id, @AuthenticationPrincipal Jwt jwt) {
        return service.receive(id, jwt.getSubject());
    }

    @PostMapping("/api/don-hang/{id}/ho-tro")
    public Tracking support(@PathVariable int id, @AuthenticationPrincipal Jwt jwt) {
        return service.support(id, jwt.getSubject());
    }

    @GetMapping("/api/nhan-vien/van-chuyen/ho-tro")
    public List<Support> requests() {
        return service.requests();
    }

    @GetMapping("/api/nhan-vien/van-chuyen/{id}")
    public Tracking lookup(@PathVariable int id) {
        return service.lookup(id);
    }

    @PostMapping("/api/nhan-vien/van-chuyen/{id}/da-ho-tro")
    public Tracking resolve(@PathVariable int id) {
        return service.resolve(id);
    }

    @PutMapping("/api/nhan-vien/van-chuyen/{id}")
    public Tracking edit(@PathVariable int id, @RequestBody Shipment s) {
        return service.edit(id, s);
    }
}
