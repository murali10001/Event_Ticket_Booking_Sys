package com.example.backend.booking.controller;

import com.example.backend.booking.dto.BookTicketsRequest;
import com.example.backend.booking.dto.BookingResponse;
import com.example.backend.booking.model.BookingStatus;
import com.example.backend.booking.service.BookingService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, BookingControllerTest.MethodSecurityConfig.class})
class BookingControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookingService bookingService;

    private BookingResponse sampleBooking(BookingStatus status) {
        return new BookingResponse(
                10L,
                1L,
                "EVT-100",
                "Rock Fest",
                "City Stadium",
                LocalDateTime.of(2027, 6, 1, 19, 0),
                2,
                new BigDecimal("100.00"),
                LocalDateTime.of(2026, 12, 11, 20, 0),
                status
        );
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void bookTickets_validRequest_returns201() throws Exception {
        when(bookingService.bookTickets(eq(1L), eq(new BookTicketsRequest(2)), eq("user@example.com")))
                .thenReturn(sampleBooking(BookingStatus.CONFIRMED));

        mockMvc.perform(post("/api/events/1/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.tickets").value(2))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void bookTickets_zeroOrFractionalTickets_returns400() throws Exception {
        mockMvc.perform(post("/api/events/1/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/events/1/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 1.5}"))
                .andExpect(status().isBadRequest());

        verify(bookingService, never()).bookTickets(any(), any(), any());
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getMyBookings_returns200() throws Exception {
        when(bookingService.getMyBookings("user@example.com"))
                .thenReturn(List.of(sampleBooking(BookingStatus.CONFIRMED)));

        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].eventCode").value("EVT-100"));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void cancelBooking_returns200() throws Exception {
        when(bookingService.cancelBooking(10L, "user@example.com"))
                .thenReturn(sampleBooking(BookingStatus.CANCELLED));

        mockMvc.perform(post("/api/bookings/10/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void bookTickets_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/events/1/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 1}"))
                .andExpect(status().isUnauthorized());
    }
}
