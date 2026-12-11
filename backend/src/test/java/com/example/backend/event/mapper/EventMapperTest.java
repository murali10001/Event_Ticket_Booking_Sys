package com.example.backend.event.mapper;

import com.example.backend.event.dto.EventRequest;
import com.example.backend.event.dto.EventResponse;
import com.example.backend.event.model.Event;
import com.example.backend.event.model.EventCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EventMapperTest {

    private final EventMapper eventMapper = new EventMapper();

    @Test
    void toEntity_mapsFieldsAndNormalizesEventCode() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 12, 25, 19, 30);
        EventRequest request = new EventRequest(
                "  evt-101  ",
                "Winter Jazz Night",
                "Symphony Hall",
                EventCategory.CONCERT,
                dateTime,
                new BigDecimal("49.99"),
                200
        );

        Event event = eventMapper.toEntity(request);

        assertThat(event.getId()).isNull();
        assertThat(event.getEventCode()).isEqualTo("EVT-101");
        assertThat(event.getName()).isEqualTo("Winter Jazz Night");
        assertThat(event.getVenue()).isEqualTo("Symphony Hall");
        assertThat(event.getCategory()).isEqualTo(EventCategory.CONCERT);
        assertThat(event.getEventDateTime()).isEqualTo(dateTime);
        assertThat(event.getTicketPrice()).isEqualByComparingTo("49.99");
        assertThat(event.getSeatsAvailable()).isEqualTo(200);
    }

    @Test
    void toResponse_mapsAllEntityFields() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 11, 15, 10, 0);
        Event event = Event.builder()
                .id(42L)
                .eventCode("CONF-2026")
                .name("Java Summit")
                .venue("Tech Center")
                .category(EventCategory.CONFERENCE)
                .eventDateTime(dateTime)
                .ticketPrice(new BigDecimal("199.50"))
                .seatsAvailable(500)
                .build();

        EventResponse response = eventMapper.toResponse(event);

        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.eventCode()).isEqualTo("CONF-2026");
        assertThat(response.name()).isEqualTo("Java Summit");
        assertThat(response.venue()).isEqualTo("Tech Center");
        assertThat(response.category()).isEqualTo(EventCategory.CONFERENCE);
        assertThat(response.eventDateTime()).isEqualTo(dateTime);
        assertThat(response.ticketPrice()).isEqualByComparingTo("199.50");
        assertThat(response.seatsAvailable()).isEqualTo(500);
    }

    @Test
    void updateEntity_updatesMutableFieldsAndPreservesId() {
        LocalDateTime initialTime = LocalDateTime.of(2026, 10, 1, 18, 0);
        LocalDateTime updatedTime = LocalDateTime.of(2026, 10, 2, 20, 0);
        Event existing = Event.builder()
                .id(7L)
                .eventCode("OLD-01")
                .name("Old Name")
                .venue("Old Venue")
                .category(EventCategory.SPORTS)
                .eventDateTime(initialTime)
                .ticketPrice(new BigDecimal("25.00"))
                .seatsAvailable(100)
                .build();

        EventRequest updateRequest = new EventRequest(
                "  new-02 ",
                "New Theatre Play",
                "Grand Playhouse",
                EventCategory.THEATRE,
                updatedTime,
                new BigDecimal("75.00"),
                150
        );

        eventMapper.updateEntity(existing, updateRequest);

        assertThat(existing.getId()).isEqualTo(7L);
        assertThat(existing.getEventCode()).isEqualTo("NEW-02");
        assertThat(existing.getName()).isEqualTo("New Theatre Play");
        assertThat(existing.getVenue()).isEqualTo("Grand Playhouse");
        assertThat(existing.getCategory()).isEqualTo(EventCategory.THEATRE);
        assertThat(existing.getEventDateTime()).isEqualTo(updatedTime);
        assertThat(existing.getTicketPrice()).isEqualByComparingTo("75.00");
        assertThat(existing.getSeatsAvailable()).isEqualTo(150);
    }

    @Test
    void normalizeEventCode_trimsAndUppercases() {
        assertThat(eventMapper.normalizeEventCode("  ab-12_cd  ")).isEqualTo("AB-12_CD");
        assertThat(eventMapper.normalizeEventCode(null)).isNull();
    }
}
