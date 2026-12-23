package com.phoneshop.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Giao hàng và hỗ trợ. Các mốc chưa được ghi nhận có giá trị null, không dùng ngày đặt thay thế. */
public final class TrackingDTO {
    private TrackingDTO() {}

    public record Event(int status, LocalDateTime at) {}
    public record Shipment(String carrier, String code, LocalDate start, LocalDate end) {}
    public record Tracking(int status, LocalDateTime received, LocalDateTime support,
                           Shipment shipment, List<Event> events) {}
    public record Support(int id, LocalDateTime requested) {}
}
