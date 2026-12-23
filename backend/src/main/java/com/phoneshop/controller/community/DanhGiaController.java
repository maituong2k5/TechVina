package com.phoneshop.controller.community;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.List;
import com.phoneshop.service.ReviewImage;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.phoneshop.dto.ThongKeDanhGiaDTO;
import com.phoneshop.repository.DanhGiaRepository;

@RestController
public class DanhGiaController {
    private final DanhGiaRepository repository;

    public DanhGiaController(DanhGiaRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/danh-gia/{maSP}/thong-ke")
    public ThongKeDanhGiaDTO thongKe(@PathVariable int maSP) {
        if (maSP <= 0) {
            throw new IllegalArgumentException("Mã sản phẩm phải lớn hơn 0.");
        }
        return repository.thongKe(maSP).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm."));
    }

    private String subject(Authentication auth, boolean required) {
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof Jwt jwt
                && jwt.getSubject() != null && !jwt.getSubject().isBlank()) return jwt.getSubject();
        if (required) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return null;
    }

    @GetMapping("/api/danh-gia/{maSP}")
    public ResponseEntity<DanhGiaRepository.Page> list(@PathVariable int maSP,
            @RequestParam(defaultValue="0") int stars, @RequestParam(defaultValue="0") int offset,
            @RequestParam(defaultValue="false") boolean photos, Authentication auth) {
        if (maSP < 1 || stars < 0 || stars > 5 || offset < 0) {
            throw new IllegalArgumentException("Bộ lọc đánh giá không hợp lệ.");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(repository.list(maSP, stars, offset, photos, subject(auth, false)));
    }

    public record Input(@Min(1) @Max(5) int soSao,
            @NotBlank @Size(max=2000) String noiDung) {}

    @PutMapping(value="/api/danh-gia/{maSP}", consumes=MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Boolean> save(@PathVariable int maSP, Authentication auth, @Valid @RequestBody Input input) {
        return Map.of("hienThi", repository.save(maSP, subject(auth,true), input.soSao(), input.noiDung().strip(), null));
    }

    @PutMapping(value="/api/danh-gia/{maSP}", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Boolean> upload(@PathVariable int maSP, Authentication auth,
            @Valid @RequestPart("review") Input input,
            @RequestPart(value="photos",required=false) List<MultipartFile> photos) {
        String author = subject(auth,true);
        if (photos != null && photos.size() > 4) throw new IllegalArgumentException("Tối đa 4 ảnh.");
        List<byte[]> images = photos == null ? List.of() : photos.stream().map(ReviewImage::encode).toList();
        return Map.of("hienThi", repository.save(maSP, author, input.soSao(), input.noiDung().strip(), images));
    }

    @GetMapping("/api/danh-gia/anh/{image}")
    public ResponseEntity<byte[]> image(@PathVariable long image) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore())
                .body(repository.photo(image));
    }

    @PutMapping("/api/danh-gia/{id}/huu-ich")
    public DanhGiaRepository.Vote vote(@PathVariable long id, Authentication auth,
            @RequestParam boolean helpful) {
        return repository.setVote(id,subject(auth,true),helpful);
    }
}
