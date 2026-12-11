package com.example.backend.event.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum EventCategory {
    CONCERT,
    CONFERENCE,
    SPORTS,
    THEATRE;

    @JsonCreator
    public static EventCategory fromValue(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Event category is required");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (EventCategory candidate : values()) {
            if (candidate.name().equals(normalized)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Unsupported event category: " + raw);
    }

    @JsonValue
    public String toJson() {
        return name();
    }
}
