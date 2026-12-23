package com.phoneshop.controller.admin;

import java.util.List;
import com.phoneshop.dto.AnhDTO;
import com.phoneshop.service.AdminAnhService;
import com.phoneshop.service.ProductImageStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class AdminAnhController {
    private static final String BASE = "/api/nhan-vien/variants/{maPB}/images";
    private final AdminAnhService service;
    private final ProductImageStore store;

    public AdminAnhController(AdminAnhService service, ProductImageStore store) {
        this.service = service;
        this.store = store;
    }

    @PostMapping(value = BASE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<AnhDTO> upload(@PathVariable int maPB, @RequestParam("files") List<MultipartFile> files) {
        return service.upload(maPB, files);
    }

    @PatchMapping(BASE + "/{maAnh}/cover")
    public List<AnhDTO> cover(@PathVariable int maPB, @PathVariable int maAnh) {
        return service.cover(maPB, maAnh);
    }

    @PutMapping(BASE + "/order")
    public List<AnhDTO> order(@PathVariable int maPB, @RequestBody List<Integer> ids) {
        return service.order(maPB, ids);
    }

    @DeleteMapping(BASE + "/{maAnh}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int maPB, @PathVariable int maAnh) {
        service.delete(maPB, maAnh);
    }

    @GetMapping(ProductImageStore.PREFIX + "{name}")
    public ResponseEntity<FileSystemResource> read(@PathVariable String name) {
        return ResponseEntity.ok().contentType(name.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .body(store.read(name));
    }
}
