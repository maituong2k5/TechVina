package com.phoneshop.service;

import com.phoneshop.dto.GioHangDTO.*;
import com.phoneshop.repository.TonKhoRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GioHangService {
    private final TonKhoRepository inventory;
    private final GiaBanService pricing;
    private final MaGiamDonService coupons;

    public GioHangService(TonKhoRepository inventory, GiaBanService pricing, MaGiamDonService coupons) {
        this.inventory = inventory;
        this.pricing = pricing;
        this.coupons = coupons;
    }

    @Transactional(readOnly = true)
    public Quote quote(Request request) {
        if (request.items() == null || request.items().size() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Set<Integer> ids = new HashSet<>();
        for (Line line : request.items()) {
            if (line == null || line.maPB() <= 0 || line.quantity() <= 0 || !ids.add(line.maPB()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Map<Integer, Integer> totals = new HashMap<>();
        if (!ids.isEmpty()) {
            for (var row : inventory.stockForCart(ids)) {
                totals.put(row.getVariantId(), Math.toIntExact(row.getQuantity()));
            }
        }
        // Toàn bộ giỏ dùng chung mốc thời gian để tránh hai giá tại ranh giới khuyến mãi.
        LocalDateTime now = LocalDateTime.now();
        List<Price> prices = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Line line : request.items()) {
            int id = line.maPB();
            int stock = totals.getOrDefault(id, 0);
            BigDecimal original = pricing.layGiaGoc(id);
            BigDecimal price = pricing.tinhGiaSauGiam(id, original, now);
            if (price == null || price.signum() <= 0) {
                stock = 0;
                price = BigDecimal.ZERO;
            }
            prices.add(new Price(id, original, price, stock));
            if (line.selected() && stock >= line.quantity())
                subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(line.quantity())));
        }
        return new Quote(prices, subtotal, coupons.calculate(request.code(), subtotal));
    }
}
