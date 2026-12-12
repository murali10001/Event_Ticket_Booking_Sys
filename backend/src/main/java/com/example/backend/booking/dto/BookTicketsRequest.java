package com.example.backend.booking.dto;

import com.example.backend.event.dto.WholeNumberIntegerDeserializer;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;

public record BookTicketsRequest(
        @NotNull(message = "Ticket count is required")
        @Min(value = 1, message = "Ticket count must be at least 1")
        @JsonDeserialize(using = WholeNumberIntegerDeserializer.class)
        Integer tickets
) {
}
