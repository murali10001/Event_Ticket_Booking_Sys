package com.example.backend.booking.dto;

import com.example.backend.booking.model.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long eventId,
        String eventCode,
        String eventName,
        String venue,
        LocalDateTime eventDateTime,
        Integer tickets,
        BigDecimal totalPrice,
        LocalDateTime bookedAt,
        BookingStatus status
) {
}
