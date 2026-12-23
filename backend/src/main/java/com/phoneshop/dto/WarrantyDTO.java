package com.phoneshop.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Dữ liệu bảo hành trao đổi với khách hàng và nhân viên. Ngày hết hạn được tính theo tháng lịch. */
public final class WarrantyDTO {
    private WarrantyDTO() {}

    public record Registration(String imei, String provider, LocalDate start, int months) {}
    public record Claim(String description) {}
    public record Ticket(int id, int line, int unit, String name, int orderId, String description,
                         LocalDateTime created, int status) {}
    // line là MaCTDH. unit đánh số từ 1 trong dòng, vì một phiên bản có thể mua nhiều máy.
    public record Device(int line, int unit, int orderId, String name, String color, Integer rom,
                         String image, String imei, String provider, LocalDate start, int months,
                         LocalDate end) {}
    public record Dashboard(LocalDate today, List<Device> devices, List<Ticket> tickets) {}
}
