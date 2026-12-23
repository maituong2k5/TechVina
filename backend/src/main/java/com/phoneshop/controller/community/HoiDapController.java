package com.phoneshop.controller.community;

import com.phoneshop.repository.HoiDapRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/hoi-dap/{maSP}")
public class HoiDapController {
    private final HoiDapRepository repository;

    public HoiDapController(HoiDapRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public HoiDapRepository.Page list(@PathVariable int maSP, @RequestParam(required=false) Long before) {
        if (maSP < 1 || (before != null && before < 1)) throw new IllegalArgumentException("Tham số không hợp lệ.");
        return repository.list(maSP, before == null ? Long.MAX_VALUE : before);
    }

    public record Input(@NotBlank @Size(max=2000) String noiDung) {}

    @PostMapping({"", "/{parent}/tra-loi"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publish(@PathVariable int maSP, @PathVariable(required=false) Long parent,
            Authentication auth, @Valid @RequestBody Input input) {
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Jwt jwt)
                || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        boolean staff = auth.getAuthorities().stream().anyMatch(role ->
                "ROLE_ADMIN".equals(role.getAuthority()) || "ROLE_STAFF".equals(role.getAuthority()));
        repository.publish(maSP, parent, jwt.getSubject(), staff, input.noiDung().strip());
    }
}