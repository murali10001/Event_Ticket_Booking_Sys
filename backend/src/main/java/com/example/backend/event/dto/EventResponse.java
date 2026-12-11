package com.example.backend.event.dto;

import com.example.backend.event.model.EventCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String eventCode,
        String name,
        String venue,
        EventCategory category,
        LocalDateTime eventDateTime,
        BigDecimal ticketPrice,
        Integer seatsAvailable
) {
}
