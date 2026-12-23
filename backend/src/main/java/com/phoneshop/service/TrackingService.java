package com.phoneshop.service;

import com.phoneshop.dto.TrackingDTO.*;
import com.phoneshop.repository.TrackingRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TrackingService {
    private final TrackingRepository repo;

    public TrackingService(TrackingRepository repo) { this.repo = repo; }

    @Transactional(readOnly = true)
    public Tracking detail(int id, String sub) {
        repo.owned(id, sub, false);
        return repo.tracking(id);
    }

    // Xác nhận nhận hàng không thay đổi trạng thái thu tiền COD hoặc số lượng tồn kho.
    @Transactional
    public Tracking receive(int id, String sub) {
        int status = repo.owned(id, sub, true);
        if (status != 4 && status != 5) throw new ResponseStatusException(HttpStatus.CONFLICT);
        repo.markReceived(id);
        return repo.tracking(id);
    }

    @Transactional
    public Tracking support(int id, String sub) {
        repo.owned(id, sub, true);
        repo.requestSupport(id);
        return repo.tracking(id);
    }

    public List<Support> requests() { return repo.requests(); }

    @Transactional(readOnly = true)
    public Tracking lookup(int id) { return repo.tracking(id); }

    @Transactional
    public Tracking resolve(int id) {
        repo.resolve(id);
        return repo.tracking(id);
    }

    @Transactional
    public Tracking edit(int id, Shipment s) {
        var states = repo.lockStatus(id);
        if (states.isEmpty() || states.get(0)>=5) throw new ResponseStatusException(HttpStatus.CONFLICT);
        if (s.carrier()==null || s.code()==null || s.carrier().isBlank() || s.code().isBlank() ||
            s.carrier().length()>100 || s.code().length()>80 || s.start()==null ||
            s.end()==null || s.end().isBefore(s.start())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        repo.saveShipment(id, s);
        return repo.tracking(id);
    }
}
