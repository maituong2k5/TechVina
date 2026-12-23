package com.phoneshop.controller.admin;

import java.util.List;
import com.phoneshop.dto.ProductSpecifications.*;
import com.phoneshop.service.AdminThongSoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nhan-vien/products/{maSP}/specifications")
public class AdminThongSoController {
    private final AdminThongSoService service;

    public AdminThongSoController(AdminThongSoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Group> list(@PathVariable int maSP) {
        return service.list(maSP);
    }

    @PutMapping("/{maThongSo}")
    public List<Group> put(@PathVariable int maSP, @PathVariable int maThongSo, @Valid @RequestBody Value body) {
        return service.save(maSP, List.of(new Entry(maThongSo, body.giaTri())));
    }

    @PatchMapping
    public List<Group> patch(@PathVariable int maSP, @Valid @RequestBody Batch body) {
        return service.save(maSP, body.thongSo());
    }

    @DeleteMapping("/{maThongSo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int maSP, @PathVariable int maThongSo) {
        service.delete(maSP, maThongSo);
    }
}
