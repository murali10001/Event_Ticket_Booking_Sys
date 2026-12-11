package com.example.backend.event.controller;

import com.example.backend.event.dto.AddSeatsRequest;
import com.example.backend.event.dto.EventRequest;
import com.example.backend.event.dto.EventResponse;
import com.example.backend.event.model.EventCategory;
import com.example.backend.event.service.EventService;
import com.example.backend.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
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
@Import({GlobalExceptionHandler.class, EventControllerSecurityTest.MethodSecurityConfig.class})
class EventControllerSecurityTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    private static final String VALID_EVENT_BODY = """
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

    @Test
    @WithMockUser(roles = "USER")
    void createEvent_asNonAdminUser_returns403() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(eventService, never()).createEvent(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateEvent_asNonAdminUser_returns403() throws Exception {
        mockMvc.perform(put("/api/events/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(eventService, never()).updateEvent(any(), any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteEvent_asNonAdminUser_returns403() throws Exception {
        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(eventService, never()).deleteEvent(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void addSeats_asNonAdminUser_returns403() throws Exception {
        mockMvc.perform(post("/api/events/1/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 25}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(eventService, never()).addSeats(any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminEndpoints_asAdmin_succeed() throws Exception {
        EventResponse response = new EventResponse(
                1L,
                "EVT-100",
                "Winter Gala",
                "City Arena",
                EventCategory.CONCERT,
                LocalDateTime.of(2026, 12, 25, 19, 30),
                new BigDecimal("99.50"),
                250
        );
        when(eventService.createEvent(any(EventRequest.class))).thenReturn(response);
        when(eventService.updateEvent(eq(1L), any(EventRequest.class))).thenReturn(response);
        doNothing().when(eventService).deleteEvent(1L);
        when(eventService.addSeats(eq(1L), eq(new AddSeatsRequest(25)))).thenReturn(response);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/events/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_BODY))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/events/1/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seats\": 25}"))
                .andExpect(status().isOk());
    }
}
