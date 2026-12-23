package com.phoneshop.controller.account;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.phoneshop.service.DiaChiService;
import com.phoneshop.service.DiaChiService.Address;

@RestController
@RequestMapping("/api/dia-chi")
public class DiaChiController {
    private final DiaChiService service;
    public DiaChiController(DiaChiService service) { this.service = service; }

    @GetMapping
    public List<Address> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(jwt.getSubject());
    }
    @PostMapping
    public List<Address> create(@AuthenticationPrincipal Jwt jwt,@RequestBody Address address) {
        return service.save(jwt.getSubject(), null, address);
    }
    @PutMapping("/{id}")
    public List<Address> edit(@AuthenticationPrincipal Jwt jwt,@PathVariable int id,@RequestBody Address address) {
        return service.save(jwt.getSubject(), id, address);
    }
    @PutMapping("/{id}/mac-dinh")
    public List<Address> makeDefault(@AuthenticationPrincipal Jwt jwt,@PathVariable int id) {
        return service.makeDefault(jwt.getSubject(),id);
    }
    @DeleteMapping("/{id}")
    public List<Address> delete(@AuthenticationPrincipal Jwt jwt,@PathVariable int id) {
        return service.delete(jwt.getSubject(),id);
    }
}