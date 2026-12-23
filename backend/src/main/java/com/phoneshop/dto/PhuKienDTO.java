package com.phoneshop.dto;

import java.math.BigDecimal;

/** Item là kết quả truy vấn sản phẩm. Accessory bổ sung giá hiện tại và lượng còn bán. */
public final class PhuKienDTO {
    private PhuKienDTO() {}

    public record Item(int product, int variant, String sku, String name, String color, String image) {}
    public record Accessory(int maSP, int maPB, String sku, String tenSP, String tenMau, String anh,
            BigDecimal gia, BigDecimal giaSauGiam, long soLuongTon) {}
}
