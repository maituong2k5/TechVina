package com.phoneshop.dto;

import com.phoneshop.service.MaGiamDonService;
import java.math.BigDecimal;
import java.util.List;

/** Báo giá trả về mọi phiên bản để cập nhật giỏ. Chỉ dòng đã chọn và đủ tồn mới được tính tiền. */
public final class GioHangDTO {
    private GioHangDTO() {}

    public record Line(int maPB, int quantity, boolean selected) {}
    public record Request(List<Line> items, String code) {}
    public record Price(int maPB, BigDecimal giaGoc, BigDecimal gia, int soLuongTon) {}
    public record Quote(List<Price> items, BigDecimal subtotal, MaGiamDonService.Discount discount) {}
}
