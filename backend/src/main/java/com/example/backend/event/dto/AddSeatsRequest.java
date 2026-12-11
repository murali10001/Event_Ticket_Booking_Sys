package com.example.backend.event.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;

public record AddSeatsRequest(
        @NotNull(message = "Seats count is required")
        @Min(value = 1, message = "Seats must be a positive whole number")
        @JsonDeserialize(using = WholeNumberIntegerDeserializer.class)
        Integer seats
) {
}
