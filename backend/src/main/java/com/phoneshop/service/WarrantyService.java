package com.phoneshop.service;

import com.phoneshop.dto.WarrantyDTO.*;
import com.phoneshop.repository.WarrantyRepository;
import java.time.*;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WarrantyService {
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final WarrantyRepository repo;

    public WarrantyService(WarrantyRepository repo) { this.repo = repo; }

    @Transactional(readOnly = true)
    public Dashboard list(String sub) {
        return new Dashboard(LocalDate.now(VN), repo.customerDevices(sub), repo.customerTickets(sub));
    }

    // Khóa máy trong cùng giao dịch với bước kiểm tra và tạo phiếu để tránh gửi trùng.
    @Transactional
    public List<Ticket> request(String sub, int line, int unit, Claim claim) {
        if (claim.description() == null || claim.description().isBlank() || claim.description().length() > 1000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var end = repo.lockExpiry(sub, line, unit).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var now = LocalDateTime.now(VN);
        if (end.isBefore(now.toLocalDate()) || repo.hasOpenTicket(line, unit))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        repo.insertTicket(line, unit, claim.description().strip(), now);
        return repo.customerTickets(sub);
    }

    public List<Device> lookup(int id) { return repo.orderDevices(id); }

    @Transactional
    public void activate(int line, int unit, Registration data) {
        if (data.imei()==null || !data.imei().matches("[0-9]{15}") || data.provider()==null ||
            data.provider().isBlank() || data.provider().length()>120 || data.start()==null ||
            data.start().isAfter(LocalDate.now(VN)) || data.months()<1 || data.months()>120 || unit<1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var ordered = repo.lockOrderDate(line, unit);
        if (ordered.isEmpty() || data.start().isBefore(ordered.get()))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        try {
            repo.insertRegistration(line, unit, data);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    public List<Ticket> queue() { return repo.allTickets(); }

    // Phiếu đi theo thứ tự chờ tiếp nhận (1), đang kiểm tra (2), hoàn tất (3).
    @Transactional
    public List<Ticket> advance(int id, int status) {
        if (status < 2 || status > 3 || !repo.advance(id, status))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        return queue();
    }
}
