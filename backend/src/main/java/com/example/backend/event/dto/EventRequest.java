package com.example.backend.event.dto;

import com.example.backend.event.model.EventCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank(message = "Event code is required")
        @Size(max = 64, message = "Event code must not exceed 64 characters")
        String eventCode,

        @NotBlank(message = "Event name is required")
        @Size(max = 200, message = "Event name must not exceed 200 characters")
        String name,

        @NotBlank(message = "Venue is required")
        @Size(max = 200, message = "Venue must not exceed 200 characters")
        String venue,

        @NotNull(message = "Category is required")
        EventCategory category,

        @NotNull(message = "Event date and time is required")
        LocalDateTime eventDateTime,

        @NotNull(message = "Ticket price is required")
        @DecimalMin(value = "0.00", inclusive = true, message = "Ticket price must be zero or positive")
        @Digits(integer = 8, fraction = 2, message = "Ticket price must have at most 8 integer digits and 2 decimal places")
        BigDecimal ticketPrice,

        @NotNull(message = "Seats available is required")
        @Min(value = 0, message = "Seats available must be zero or positive")
        @JsonDeserialize(using = WholeNumberIntegerDeserializer.class)
        Integer seatsAvailable
) {
}
