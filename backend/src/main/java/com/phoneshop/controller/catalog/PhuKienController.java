package com.phoneshop.controller.catalog;

import com.phoneshop.dto.PhuKienDTO.Accessory;
import com.phoneshop.service.PhuKienService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class PhuKienController {
    private final PhuKienService service;

    public PhuKienController(PhuKienService service) { this.service = service; }

    @GetMapping("/api/san-pham/{maSP}/phu-kien")
    public List<Accessory> list(@PathVariable int maSP) {
        return service.list(maSP);
    }
}
