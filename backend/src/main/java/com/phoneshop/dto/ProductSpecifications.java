package com.phoneshop.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public final class ProductSpecifications {
    private ProductSpecifications() {}

    public record Group(int maNhom, String tenNhom, List<Field> danhSachThongSo) {}
    public record Field(int maThongSo, String tenThongSo, String donVi, String giaTri) {}
    public record Value(@NotBlank String giaTri) {}
    public record Entry(@NotNull @Positive Integer maThongSo, @NotBlank String giaTri) {}
    public record Batch(@NotEmpty @Size(max = 200) List<@NotNull @Valid Entry> thongSo) {}
}
