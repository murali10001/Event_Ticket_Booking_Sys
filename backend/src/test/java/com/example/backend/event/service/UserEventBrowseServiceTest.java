package com.example.backend.event.service;

import com.example.backend.event.dto.EventResponse;
import com.example.backend.event.mapper.EventMapper;
import com.example.backend.event.model.Event;
import com.example.backend.event.model.EventCategory;
import com.example.backend.event.repository.EventRepository;
import com.example.backend.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserEventBrowseServiceTest {

    @Mock
    private EventRepository eventRepository;

    private EventService eventService;

    @BeforeEach
    void setUp() {
        eventService = new EventService(eventRepository, new EventMapper());
    }

    private Event buildEvent(Long id, String code, LocalDateTime dateTime) {
        return Event.builder()
                .id(id)
                .eventCode(code)
                .name("Tech Conf")
                .venue("Convention Hall")
                .category(EventCategory.CONFERENCE)
                .eventDateTime(dateTime)
                .ticketPrice(new BigDecimal("120.00"))
                .seatsAvailable(50)
                .build();
    }

    @Test
    void getUpcomingEvents_returnsUpcomingEventsOrderedByDate() {
        Event upcoming = buildEvent(1L, "EVT-200", LocalDateTime.now().plusDays(10));
        when(eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(any(LocalDateTime.class)))
                .thenReturn(List.of(upcoming));

        List<EventResponse> results = eventService.getUpcomingEvents();

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().eventCode()).isEqualTo("EVT-200");
        verify(eventRepository).findByEventDateTimeAfterOrderByEventDateTimeAsc(any(LocalDateTime.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchEvents_executesSpecificationAndMapsResults() {
        Event upcoming = buildEvent(1L, "EVT-200", LocalDateTime.now().plusDays(10));
        when(eventRepository.findAll(any(Specification.class), any(org.springframework.data.domain.Sort.class)))
                .thenReturn(List.of(upcoming));

        List<EventResponse> results = eventService.searchEvents(
                "Tech", null, EventCategory.CONFERENCE, null, null, null, null
        );

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().name()).isEqualTo("Tech Conf");
    }

    @Test
    void searchEvents_whenStartDateAfterEndDate_throwsBadRequest() {
        LocalDateTime start = LocalDateTime.of(2027, 6, 10, 0, 0);
        LocalDateTime end = LocalDateTime.of(2027, 6, 1, 0, 0);

        assertThatThrownBy(() -> eventService.searchEvents(null, null, null, start, end, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("startDate");
    }

    @Test
    void searchEvents_whenMinPriceGreaterThanMaxPrice_throwsBadRequest() {
        assertThatThrownBy(() -> eventService.searchEvents(
                null, null, null, null, null, new BigDecimal("200.00"), new BigDecimal("100.00")
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("minPrice");
    }
}
