package com.example.backend.event.mapper;

import com.example.backend.event.dto.EventRequest;
import com.example.backend.event.dto.EventResponse;
import com.example.backend.event.model.Event;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class EventMapper {

    public Event toEntity(EventRequest request) {
        return Event.builder()
                .eventCode(normalizeEventCode(request.eventCode()))
                .name(request.name().trim())
                .venue(request.venue().trim())
                .category(request.category())
                .eventDateTime(request.eventDateTime())
                .ticketPrice(request.ticketPrice())
                .seatsAvailable(request.seatsAvailable())
                .build();
    }

    public void updateEntity(Event target, EventRequest request) {
        target.setEventCode(normalizeEventCode(request.eventCode()));
        target.setName(request.name().trim());
        target.setVenue(request.venue().trim());
        target.setCategory(request.category());
        target.setEventDateTime(request.eventDateTime());
        target.setTicketPrice(request.ticketPrice());
        target.setSeatsAvailable(request.seatsAvailable());
    }

    public EventResponse toResponse(Event entity) {
        return new EventResponse(
                entity.getId(),
                entity.getEventCode(),
                entity.getName(),
                entity.getVenue(),
                entity.getCategory(),
                entity.getEventDateTime(),
                entity.getTicketPrice(),
                entity.getSeatsAvailable()
        );
    }

    public String normalizeEventCode(String rawCode) {
        return rawCode == null ? null : rawCode.trim().toUpperCase(Locale.ROOT);
    }
}
