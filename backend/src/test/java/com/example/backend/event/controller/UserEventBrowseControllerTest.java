package com.example.backend.event.controller;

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
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, UserEventBrowseControllerTest.MethodSecurityConfig.class})
class UserEventBrowseControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    private EventResponse sampleEvent() {
        return new EventResponse(
                1L,
                "EVT-100",
                "Winter Gala",
                "City Arena",
                EventCategory.CONCERT,
                LocalDateTime.of(2027, 12, 25, 19, 30),
                new BigDecimal("99.50"),
                250
        );
    }

    @Test
    @WithMockUser(roles = "USER")
    void getUpcomingEvents_asAuthenticatedUser_returns200WithEvents() throws Exception {
        when(eventService.getUpcomingEvents()).thenReturn(List.of(sampleEvent()));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].eventCode").value("EVT-100"))
                .andExpect(jsonPath("$[0].name").value("Winter Gala"));

        verify(eventService).getUpcomingEvents();
    }

    @Test
    @WithMockUser(roles = "USER")
    void searchEvents_withFilters_returns200WithMatchingEvents() throws Exception {
        when(eventService.searchEvents(
                eq("Winter"),
                eq("City"),
                eq(EventCategory.CONCERT),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(new BigDecimal("50.00")),
                eq(new BigDecimal("150.00"))
        )).thenReturn(List.of(sampleEvent()));

        mockMvc.perform(get("/api/events/search")
                        .param("name", "Winter")
                        .param("venue", "City")
                        .param("category", "CONCERT")
                        .param("startDate", "2027-12-01T00:00:00")
                        .param("endDate", "2027-12-31T23:59:59")
                        .param("minPrice", "50.00")
                        .param("maxPrice", "150.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventCode").value("EVT-100"));
    }

    @Test
    void getUpcomingEvents_withoutAuthentication_returns200() throws Exception {
        when(eventService.getUpcomingEvents()).thenReturn(List.of(sampleEvent()));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventCode").value("EVT-100"));
    }
}
