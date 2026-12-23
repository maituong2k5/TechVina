package com.phoneshop.controller.orders;

import com.phoneshop.dto.GioHangDTO.Quote;
import com.phoneshop.dto.GioHangDTO.Request;
import com.phoneshop.service.GioHangService;
import org.springframework.web.bind.annotation.*;

@RestController
public class GioHangController {
    private final GioHangService service;

    public GioHangController(GioHangService service) { this.service = service; }

    // Báo giá không giữ hàng. Khi đặt đơn, DonHangService kiểm tra lại giá và khóa tồn kho.
    @PostMapping("/api/gio-hang/bao-gia")
    public Quote quote(@RequestBody Request request) {
        return service.quote(request);
    }
}
