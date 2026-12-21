package com.demo.wellness_center.adapter.web.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class CrmStatDto {
    public record CustomerStat(UUID userId, LocalDateTime registeredAt, long bookings, long completed,
                               LocalDate lastBookingDate) {}

    public record ServiceStat(UUID serviceId, long bookings, long seats) {}

    public record DayCount(LocalDate date, long count) {}

    public record ServiceRating(UUID serviceId, long reviews, double average) {}
}
