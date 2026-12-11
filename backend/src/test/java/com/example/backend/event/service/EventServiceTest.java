package com.example.backend.event.service;

import com.example.backend.event.dto.AddSeatsRequest;
import com.example.backend.event.dto.EventRequest;
import com.example.backend.event.dto.EventResponse;
import com.example.backend.event.mapper.EventMapper;
import com.example.backend.event.model.Event;
import com.example.backend.event.model.EventCategory;
import com.example.backend.event.repository.EventRepository;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.DuplicateResourceException;
import com.example.backend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    private EventMapper eventMapper;
    private EventService eventService;

    private LocalDateTime sampleDateTime;

    @BeforeEach
    void setUp() {
        eventMapper = new EventMapper();
        eventService = new EventService(eventRepository, eventMapper);
        sampleDateTime = LocalDateTime.of(2026, 12, 20, 19, 0);
    }

    @Test
    void createEvent_normalizesCodeAndSavesSuccessfully() {
        EventRequest request = new EventRequest(
                "  rock-2026 ",
                "Rock Festival",
                "Arena One",
                EventCategory.CONCERT,
                sampleDateTime,
                new BigDecimal("89.99"),
                300
        );

        when(eventRepository.existsByEventCodeIgnoreCase("ROCK-2026")).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        EventResponse response = eventService.createEvent(request);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(captor.capture());
        assertThat(captor.getValue().getEventCode()).isEqualTo("ROCK-2026");

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.eventCode()).isEqualTo("ROCK-2026");
        assertThat(response.name()).isEqualTo("Rock Festival");
        assertThat(response.seatsAvailable()).isEqualTo(300);
    }

    @Test
    void createEvent_duplicateEventCode_throwsDuplicateResourceException() {
        EventRequest request = new EventRequest(
                "rock-2026",
                "Rock Festival",
                "Arena One",
                EventCategory.CONCERT,
                sampleDateTime,
                new BigDecimal("89.99"),
                300
        );

        when(eventRepository.existsByEventCodeIgnoreCase("ROCK-2026")).thenReturn(true);

        assertThatThrownBy(() -> eventService.createEvent(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("ROCK-2026");

        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_sameEventCodeForSameId_succeeds() {
        Event existing = sampleEvent(10L, "CONF-1", 100);
        EventRequest request = new EventRequest(
                " conf-1 ",
                "Updated Summit",
                "New Hall",
                EventCategory.CONFERENCE,
                sampleDateTime,
                new BigDecimal("120.00"),
                250
        );

        when(eventRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeIgnoreCaseAndIdNot("CONF-1", 10L)).thenReturn(false);
        when(eventRepository.save(existing)).thenReturn(existing);

        EventResponse response = eventService.updateEvent(10L, request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.eventCode()).isEqualTo("CONF-1");
        assertThat(response.name()).isEqualTo("Updated Summit");
        assertThat(response.seatsAvailable()).isEqualTo(250);
    }

    @Test
    void updateEvent_conflictingEventCodeOnDifferentId_throwsDuplicateResourceException() {
        Event existing = sampleEvent(10L, "CONF-1", 100);
        EventRequest request = new EventRequest(
                "CONF-2",
                "Updated Summit",
                "New Hall",
                EventCategory.CONFERENCE,
                sampleDateTime,
                new BigDecimal("120.00"),
                250
        );

        when(eventRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeIgnoreCaseAndIdNot("CONF-2", 10L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.updateEvent(10L, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("CONF-2");

        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_missingEvent_throwsResourceNotFoundException() {
        EventRequest request = new EventRequest(
                "CONF-1",
                "Summit",
                "Hall",
                EventCategory.CONFERENCE,
                sampleDateTime,
                new BigDecimal("50.00"),
                50
        );

        when(eventRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.updateEvent(999L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void deleteEvent_existingEvent_deletesSuccessfully() {
        Event existing = sampleEvent(5L, "SPR-1", 80);
        when(eventRepository.findById(5L)).thenReturn(Optional.of(existing));

        eventService.deleteEvent(5L);

        verify(eventRepository).delete(existing);
    }

    @Test
    void deleteEvent_missingEvent_throwsResourceNotFoundException() {
        when(eventRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.deleteEvent(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("404");

        verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    void addSeats_validPositiveSeats_incrementsWithPessimisticLock() {
        Event existing = sampleEvent(3L, "THR-1", 100);
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(existing));
        when(eventRepository.save(existing)).thenReturn(existing);

        EventResponse response = eventService.addSeats(3L, new AddSeatsRequest(50));

        assertThat(existing.getSeatsAvailable()).isEqualTo(150);
        assertThat(response.seatsAvailable()).isEqualTo(150);
        verify(eventRepository).findByIdForUpdate(3L);
        verify(eventRepository).save(existing);
    }

    @Test
    void addSeats_missingEvent_throwsResourceNotFoundException() {
        when(eventRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.addSeats(99L, new AddSeatsRequest(10)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void addSeats_nonPositiveSeats_throwsBadRequestWithoutMutation() {
        assertThatThrownBy(() -> eventService.addSeats(3L, new AddSeatsRequest(0)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> eventService.addSeats(3L, new AddSeatsRequest(-5)))
                .isInstanceOf(BadRequestException.class);

        verify(eventRepository, never()).findByIdForUpdate(any());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void addSeats_integerOverflow_throwsBadRequestWithoutMutatingSeats() {
        Event existing = sampleEvent(3L, "THR-1", Integer.MAX_VALUE - 5);
        when(eventRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> eventService.addSeats(3L, new AddSeatsRequest(10)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("maximum");

        assertThat(existing.getSeatsAvailable()).isEqualTo(Integer.MAX_VALUE - 5);
        verify(eventRepository, never()).save(any());
    }

    private Event sampleEvent(Long id, String code, int seats) {
        return Event.builder()
                .id(id)
                .eventCode(code)
                .name("Sample Event")
                .venue("Main Venue")
                .category(EventCategory.CONCERT)
                .eventDateTime(sampleDateTime)
                .ticketPrice(new BigDecimal("45.00"))
                .seatsAvailable(seats)
                .build();
    }
}
