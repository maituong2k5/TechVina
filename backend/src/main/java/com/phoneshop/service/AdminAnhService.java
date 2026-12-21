package com.phoneshop.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.phoneshop.dto.AnhDTO;
import com.phoneshop.entity.Anh;
import com.phoneshop.entity.PhienBan;
import com.phoneshop.repository.AnhRepository;
import com.phoneshop.repository.PhienBanRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AdminAnhService {
    private final AnhRepository images;
    private final PhienBanRepository variants;
    private final ProductImageStore store;

    public AdminAnhService(AnhRepository images, PhienBanRepository variants, ProductImageStore store) {
        this.images = images;
        this.variants = variants;
        this.store = store;
    }

    private PhienBan lock(int id) {
        return variants.findByMaPBForUpdate(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiên bản"));
    }

    private List<Anh> list(int id) {
        return new ArrayList<>(images.findByPhienBan_MaPBOrderByThuTuHienThiAsc(id));
    }

    private List<AnhDTO> result(List<Anh> rows) {
        return rows.stream().map(a -> new AnhDTO(a.getMaAnh(), a.getDuongDanAnh(), a.getThuTuHienThi())).toList();
    }

    public List<AnhDTO> upload(int id, List<MultipartFile> files) {
        if (files == null || files.isEmpty() || files.size() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mỗi lần gửi từ 1 đến 5 ảnh");
        }
        PhienBan variant = lock(id);
        var rows = list(id);
        int position = rows.isEmpty() ? 0 : rows.getLast().getThuTuHienThi();
        for (var file : files) {
            Anh image = new Anh();
            image.setPhienBan(variant);
            image.setDuongDanAnh(store.save(file));
            image.setThuTuHienThi(++position);
            rows.add(images.save(image));
        }
        return result(rows);
    }

    private Anh take(List<Anh> rows, int imageId) {
        Anh selected = rows.stream().filter(a -> a.getMaAnh() == imageId).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ảnh không thuộc phiên bản"));
        rows.remove(selected);
        return selected;
    }

    public List<AnhDTO> cover(int id, int imageId) {
        lock(id);
        var rows = list(id);
        var selected = take(rows, imageId);
        rows.addFirst(selected);
        return renumber(rows);
    }

    public List<AnhDTO> order(int id, List<Integer> ids) {
        lock(id);
        var rows = list(id);
        Map<Integer, Anh> byId = rows.stream().collect(Collectors.toMap(Anh::getMaAnh, a -> a));
        if (ids.size() != rows.size() || ids.stream().distinct().count() != ids.size()
                || !byId.keySet().containsAll(ids)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gửi đủ mã ảnh của phiên bản, mỗi mã một lần");
        }
        return renumber(ids.stream().map(byId::get).toList());
    }

    private List<AnhDTO> renumber(List<Anh> rows) {
        // MySQL requires positive, unique positions even during a swap.
        int offset = rows.stream().mapToInt(Anh::getThuTuHienThi).max().orElse(0);
        for (int i = 0; i < rows.size(); i++) rows.get(i).setThuTuHienThi(offset + i + 1);
        images.flush();
        for (int i = 0; i < rows.size(); i++) rows.get(i).setThuTuHienThi(i + 1);
        images.flush();
        return result(rows);
    }

    public void delete(int id, int imageId) {
        lock(id);
        var rows = list(id);
        Anh removed = take(rows, imageId);
        images.delete(removed);
        images.flush();
        renumber(rows);
        if (!images.existsByDuongDanAnh(removed.getDuongDanAnh())) {
            store.deleteAfterCommit(removed.getDuongDanAnh());
        }
    }
}
