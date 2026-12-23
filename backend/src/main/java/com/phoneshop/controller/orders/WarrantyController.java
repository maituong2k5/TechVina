package com.phoneshop.controller.orders;

import com.phoneshop.dto.WarrantyDTO.*;
import com.phoneshop.service.WarrantyService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Khách chỉ tra cứu bằng danh tính từ JWT. Đường dẫn nhân viên được bảo vệ trong SecurityConfig. */
@RestController
public class WarrantyController {
    private static final String CUSTOMER = "/api/khach-hang/bao-hanh";
    private static final String STAFF = "/api/nhan-vien/bao-hanh";
    private final WarrantyService service;

    public WarrantyController(WarrantyService service) { this.service = service; }

    @GetMapping(CUSTOMER)
    public Dashboard list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(jwt.getSubject());
    }

    @PostMapping(CUSTOMER+"/{line}/{unit}")
    public List<Ticket> request(@AuthenticationPrincipal Jwt jwt, @PathVariable int line,
            @PathVariable int unit, @RequestBody Claim claim) {
        return service.request(jwt.getSubject(), line, unit, claim);
    }

    @GetMapping(STAFF+"/don/{id}")
    public List<Device> lookup(@PathVariable int id) {
        return service.lookup(id);
    }

    @PostMapping(STAFF+"/{line}/{unit}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@PathVariable int line, @PathVariable int unit, @RequestBody Registration data) {
        service.activate(line, unit, data);
    }

    @GetMapping(STAFF)
    public List<Ticket> queue() {
        return service.queue();
    }

    @PutMapping(STAFF+"/yeu-cau/{id}/{status}")
    public List<Ticket> advance(@PathVariable int id, @PathVariable int status) {
        return service.advance(id, status);
    }
}
