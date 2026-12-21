package com.phoneshop.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.phoneshop.dto.ProductSpecifications.*;
import com.phoneshop.entity.ChiTietThongSo;
import com.phoneshop.entity.SanPham;
import com.phoneshop.entity.ThongSoKyThuat;
import com.phoneshop.repository.ChiTietThongSoRepository;
import com.phoneshop.repository.SanPhamRepository;
import com.phoneshop.repository.ThongSoKyThuatRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AdminThongSoService {
    private final EntityManager em;
    private final SanPhamRepository products;
    private final ThongSoKyThuatRepository fields;
    private final ChiTietThongSoRepository values;

    public AdminThongSoService(EntityManager em, SanPhamRepository products,
            ThongSoKyThuatRepository fields, ChiTietThongSoRepository values) {
        this.em = em;
        this.products = products;
        this.fields = fields;
        this.values = values;
    }

    public List<Group> list(int id) {
        if (!products.existsById(id)) throw missingProduct();
        return groups(fields.danhSachQuanLy(), current(id));
    }

    private Map<Integer, ChiTietThongSo> current(int id) {
        return values.findBySanPham_MaSP(id).stream().collect(Collectors.toMap(
                row -> row.getThongSoKyThuat().getMaThongSo(), Function.identity()));
    }

    private List<Group> groups(List<ThongSoKyThuat> definitions, Map<Integer, ChiTietThongSo> data) {
        Map<Integer, Group> result = new LinkedHashMap<>();
        for (var field : definitions) {
            var group = field.getNhomThongSo();
            var row = data.get(field.getMaThongSo());
            result.computeIfAbsent(group.getMaNhom(), key -> new Group(key, group.getTenNhom(), new ArrayList<>()))
                    .danhSachThongSo().add(new Field(field.getMaThongSo(), field.getTenThongSo(),
                            field.getDonVi(), row == null ? null : row.getGiaTri()));
        }
        return List.copyOf(result.values());
    }

    private ResponseStatusException missingProduct() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
    }

    private SanPham lock(int id) {
        SanPham product = em.find(SanPham.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (product == null) throw missingProduct();
        return product;
    }

    @Transactional
    public List<Group> save(int id, List<Entry> changes) {
        var product = lock(id);
        var definitions = fields.danhSachQuanLy();
        var byId = definitions.stream().collect(Collectors.toMap(ThongSoKyThuat::getMaThongSo, Function.identity()));
        var seen = new HashSet<Integer>();
        for (var change : changes) {
            if (!seen.add(change.maThongSo())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trùng mã thông số " + change.maThongSo());
            }
            if (!byId.containsKey(change.maThongSo())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thông số " + change.maThongSo());
            }
            String text = change.giaTri().strip();
            if (text.isBlank() || text.getBytes(StandardCharsets.UTF_8).length > 65535) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giá trị trống hoặc vượt giới hạn TEXT");
            }
        }

        var data = current(id);
        for (var change : changes) {
            var row = data.get(change.maThongSo());
            if (row == null) {
                row = new ChiTietThongSo();
                row.setSanPham(product);
                row.setThongSoKyThuat(byId.get(change.maThongSo()));
                row.setGiaTri(change.giaTri().strip());
                data.put(change.maThongSo(), values.save(row));
            } else {
                row.setGiaTri(change.giaTri().strip());
            }
        }
        return groups(definitions, data);
    }

    @Transactional
    public void delete(int id, int fieldId) {
        lock(id);
        var row = values.findBySanPham_MaSPAndThongSoKyThuat_MaThongSo(id, fieldId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sản phẩm chưa có giá trị này"));
        values.delete(row);
    }
}
