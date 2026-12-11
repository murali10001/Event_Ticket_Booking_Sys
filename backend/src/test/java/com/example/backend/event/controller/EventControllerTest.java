package com.example.backend.event.controller;

import com.example.backend.event.dto.AddSeatsRequest;
import com.example.backend.event.dto.EventRequest;
import com.example.backend.event.dto.EventResponse;
import com.example.backend.event.model.EventCategory;
import com.example.backend.event.service.EventService;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.DuplicateResourceException;
import com.example.backend.exception.GlobalExceptionHandler;
import com.example.backend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    @Test
    void createEvent_validRequestWithLowercaseCategory_returns201() throws Exception {
        LocalDateTime dt = LocalDateTime.of(2026, 12, 25, 19, 30);
        EventResponse response = new EventResponse(
                1L,
                "EVT-100",
                "Winter Gala",
                "City Arena",
                EventCategory.CONCERT,
                dt,
                new BigDecimal("99.50"),
                250
        );

        when(eventService.createEvent(any(EventRequest.class))).thenReturn(response);

        String body = """
                {
                  "eventCode": "  evt-100 ",
                  "name": "Winter Gala",
                  "venue": "City Arena",
                  "category": "concert",
                  "eventDateTime": "2026-12-25T19:30:00",
                  "ticketPrice": 99.50,
                  "seatsAvailable": 250
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.eventCode").value("EVT-100"))
                .andExpect(jsonPath("$.category").value("CONCERT"))
                .andExpect(jsonPath("$.ticketPrice").value(99.50))
                .andExpect(jsonPath("$.seatsAvailable").value(250));
    }

    @Test
    void createEvent_missingRequiredFields_returns400WithFieldErrors() throws Exception {
        String body = """
                {
                  "eventCode": "",
                  "name": "",
                  "venue": "",
                  "ticketPrice": -5.00,
                  "seatsAvailable": -1
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.eventCode").exists())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.venue").exists())
                .andExpect(jsonPath("$.fieldErrors.category").exists())
                .andExpect(jsonPath("$.fieldErrors.eventDateTime").exists())
                .andExpect(jsonPath("$.fieldErrors.ticketPrice").exists())
                .andExpect(jsonPath("$.fieldErrors.seatsAvailable").exists());

        verify(eventService, never()).createEvent(any());
    }

    @Test
    void createEvent_ticketPriceExceedingScaleOrDigits_returns400() throws Exception {
        String body = """
                {
                  "eventCode": "EVT-101",
                  "name": "Price Test",
                  "venue": "Hall",
                  "category": "CONFERENCE",
                  "eventDateTime": "2026-12-25T19:30:00",
                  "ticketPrice": 12.345,
                  "seatsAvailable": 100
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.ticketPrice").exists());

        verify(eventService, never()).createEvent(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.5", "1.0", "\"10\"", "true"})
    void createEvent_nonWholeNumberSeatsAvailable_returns400(String rawSeatsAvailable) throws Exception {
        String body = """
                {
                  "eventCode": "EVT-102",
                  "name": "Seat Type Test",
                  "venue": "Hall",
                  "category": "SPORTS",
                  "eventDateTime": "2026-12-25T19:30:00",
                  "ticketPrice": 25.00,
                  "seatsAvailable": %s
                }
                """.formatted(rawSeatsAvailable);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(eventService, never()).createEvent(any());
    }

    @Test
    void createEvent_invalidCategory_returns400() throws Exception {
        String body = """
                {
                  "eventCode": "EVT-103",
                  "name": "Bad Category",
                  "venue": "Hall",
                  "category": "festival",
                  "eventDateTime": "2026-12-25T19:30:00",
                  "ticketPrice": 25.00,
                  "seatsAvailable": 100
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(eventService, never()).createEvent(any());
    }

    @Test
    void createEvent_duplicateEventCode_returns409() throws Exception {
        when(eventService.createEvent(any(EventRequest.class)))
                .thenThrow(new DuplicateResourceException("Event code already exists: EVT-100"));

        String body = """
                {
                  "eventCode": "EVT-100",
                  "name": "Winter Gala",
                  "venue": "City Arena",
                  "category": "CONCERT",
                  "eventDateTime": "2026-12-25T19:30:00",
                  "ticketPrice": 99.50,
                  "seatsAvailable": 250
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Event code already exists: EVT-100"));
    }

    @Test
    void createEvent_databaseUniqueConstraintViolation_returns409() throws Exception {
        when(eventService.createEvent(any(EventRequest.class)))
                .thenThrow(new DataIntegrityViolationException("uk_event_code"));

        String body = """
                {
                  "eventCode": "EVT-100",
                  "name": "Winter Gala",
                  "venue": "City Arena",
                  "category": "CONCERT",
                  "eventDateTime": "2026-12-25T19:30:00",
                  "ticketPrice": 99.50,
                  "seatsAvailable": 250
                }
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateEvent_validRequest_returns200() throws Exception {
        LocalDateTime dt = LocalDateTime.of(2026, 12, 31, 21, 0);
        EventResponse response = new EventResponse(
                5L,
                "EVT-500",
                "NYE Show",
                "Grand Hall",
                EventCategory.THEATRE,
                dt,
                new BigDecimal("120.00"),
                400
        );

        when(eventService.updateEvent(eq(5L), any(EventRequest.class))).thenReturn(response);

        String body = """
                {
                  "eventCode": "EVT-500",
                  "name": "NYE Show",
                  "venue": "Grand Hall",
                  "category": "THEATRE",
                  "eventDateTime": "2026-12-31T21:00:00",
                  "ticketPrice": 120.00,
                  "seatsAvailable": 400
                }
                """;

        mockMvc.perform(put("/api/events/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.eventCode").value("EVT-500"))
                .andExpect(jsonPath("$.category").value("THEATRE"));
    }

    @Test
    void updateEvent_missingId_returns404() throws Exception {
        when(eventService.updateEvent(eq(999L), any(EventRequest.class)))
                .thenThrow(new ResourceNotFoundException("Event not found with id: 999"));

        String body = """
                {
                  "eventCode": "EVT-500",
                  "name": "NYE Show",
                  "venue": "Grand Hall",
                  "category": "THEATRE",
                  "eventDateTime": "2026-12-31T21:00:00",
                  "ticketPrice": 120.00,
                  "seatsAvailable": 400
                }
                """;

        mockMvc.perform(put("/api/events/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateEvent_conflictingCode_returns409() throws Exception {
        when(eventService.updateEvent(eq(5L), any(EventRequest.class)))
                .thenThrow(new DuplicateResourceException("Event code already exists: EVT-OTHER"));

        String body = """
                {
                  "eventCode": "EVT-OTHER",
                  "name": "NYE Show",
                  "venue": "Grand Hall",
                  "category": "THEATRE",
                  "eventDateTime": "2026-12-31T21:00:00",
                  "ticketPrice": 120.00,
                  "seatsAvailable": 400
                }
                """;

        mockMvc.perform(put("/api/events/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void deleteEvent_existingId_returns204() throws Exception {
        doNothing().when(eventService).deleteEvent(7L);

        mockMvc.perform(delete("/api/events/7"))
                .andExpect(status().isNoContent());

        verify(eventService).deleteEvent(7L);
    }

    @Test
    void deleteEvent_missingId_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Event not found with id: 77"))
                .when(eventService).deleteEvent(77L);

        mockMvc.perform(delete("/api/events/77"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void addSeats_validPositiveInteger_returns200() throws Exception {
        EventResponse response = new EventResponse(
                3L,
                "EVT-300",
                "Cup Final",
                "National Stadium",
                EventCategory.SPORTS,
                LocalDateTime.of(2026, 11, 20, 16, 0),
                new BigDecimal("60.00"),
                150
        );

        when(eventService.addSeats(eq(3L), eq(new AddSeatsRequest(50)))).thenReturn(response);

        mockMvc.perform(post("/api/events/3/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.seatsAvailable").value(150));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"seats\": 10.5}",
            "{\"seats\": 1.0}",
            "{\"seats\": \"50\"}",
            "{\"seats\": true}",
            "{\"seats\": 0}",
            "{\"seats\": -5}",
            "{\"seats\": null}",
            "{}",
            "{\"seats\": 999999999999999}"
    })
    void addSeats_invalidSeatPayloads_return400WithoutCallingService(String payload) throws Exception {
        mockMvc.perform(post("/api/events/3/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(eventService, never()).addSeats(any(), any());
    }

    @Test
    void addSeats_missingRequestBody_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/events/3/add-seats")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(eventService, never()).addSeats(any(), any());
    }

    @Test
    void addSeats_missingEvent_returns404() throws Exception {
        when(eventService.addSeats(eq(888L), eq(new AddSeatsRequest(10))))
                .thenThrow(new ResourceNotFoundException("Event not found with id: 888"));

        mockMvc.perform(post("/api/events/888/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 10}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void addSeats_overflow_returns400() throws Exception {
        when(eventService.addSeats(eq(3L), eq(new AddSeatsRequest(100))))
                .thenThrow(new BadRequestException("Adding seats exceeds maximum allowed seat capacity"));

        mockMvc.perform(post("/api/events/3/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Adding seats exceeds maximum allowed seat capacity"));
    }
}
