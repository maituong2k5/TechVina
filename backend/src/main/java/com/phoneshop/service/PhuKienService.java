package com.phoneshop.service;

import com.phoneshop.dto.PhuKienDTO.Accessory;
import com.phoneshop.repository.PhuKienRepository;
import com.phoneshop.repository.TonKhoRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PhuKienService {
    private final PhuKienRepository accessories;
    private final GiaBanService prices;
    private final TonKhoRepository stock;

    public PhuKienService(PhuKienRepository accessories, GiaBanService prices, TonKhoRepository stock) {
        this.accessories = accessories;
        this.prices = prices;
        this.stock = stock;
    }

    @Transactional(readOnly = true)
    public List<Accessory> list(int maSP) {
        var now = LocalDateTime.now();
        var items = accessories.findForPhone(maSP);
        var result = new java.util.ArrayList<Accessory>();
        for (var item : items) {
            var base = prices.layGiaGoc(item.variant());
            if (base == null || base.signum() <= 0) continue;
            var price = prices.tinhGiaSauGiam(item.variant(), base, now);
            if (price == null || price.signum() <= 0 || price.compareTo(base) > 0) continue;
            result.add(new Accessory(item.product(),item.variant(),item.sku(),item.name(),item.color(),
                    item.image(),base,price,stock.tinhTongSoLuongTon(item.variant())));
        }
        return result;
    }
}
