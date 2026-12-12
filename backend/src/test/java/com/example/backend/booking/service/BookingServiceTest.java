package com.example.backend.booking.service;

import com.example.backend.booking.dto.BookTicketsRequest;
import com.example.backend.booking.dto.BookingResponse;
import com.example.backend.booking.mapper.BookingMapper;
import com.example.backend.booking.model.Booking;
import com.example.backend.booking.model.BookingStatus;
import com.example.backend.booking.repository.BookingRepository;
import com.example.backend.event.model.Event;
import com.example.backend.event.model.EventCategory;
import com.example.backend.event.repository.EventRepository;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.user.Role;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(bookingRepository, eventRepository, userRepository, new BookingMapper());
    }

    private User sampleUser(Long id, String email) {
        return User.builder()
                .id(id)
                .email(email)
                .passwordHash("hash")
                .role(Role.USER)
                .emailVerified(true)
                .build();
    }

    private Event sampleEvent(Long id, LocalDateTime dateTime, int seats) {
        return Event.builder()
                .id(id)
                .eventCode("EVT-100")
                .name("Rock Fest")
                .venue("City Stadium")
                .category(EventCategory.CONCERT)
                .eventDateTime(dateTime)
                .ticketPrice(new BigDecimal("50.00"))
                .seatsAvailable(seats)
                .build();
    }

    @Test
    void bookTickets_validRequest_decreasesSeatsAndStoresConfirmedBooking() {
        User user = sampleUser(1L, "user@example.com");
        Event event = sampleEvent(10L, LocalDateTime.now().plusDays(5), 20);
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        BookingResponse response = bookingService.bookTickets(10L, new BookTicketsRequest(3), "user@example.com");

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.tickets()).isEqualTo(3);
        assertThat(response.totalPrice()).isEqualByComparingTo("150.00");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(17);
        verify(eventRepository).save(event);
    }

    @Test
    void bookTickets_exceedingAvailableSeats_throwsBadRequestWithoutMutatingSeats() {
        User user = sampleUser(1L, "user@example.com");
        Event event = sampleEvent(10L, LocalDateTime.now().plusDays(5), 2);
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> bookingService.bookTickets(10L, new BookTicketsRequest(5), "user@example.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("seats");

        assertThat(event.getSeatsAvailable()).isEqualTo(2);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void bookTickets_pastEvent_throwsBadRequest() {
        User user = sampleUser(1L, "user@example.com");
        Event pastEvent = sampleEvent(10L, LocalDateTime.now().minusHours(1), 20);
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(pastEvent));

        assertThatThrownBy(() -> bookingService.bookTickets(10L, new BookTicketsRequest(1), "user@example.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("past");
    }

    @Test
    void bookTickets_missingEvent_throwsResourceNotFound() {
        User user = sampleUser(1L, "user@example.com");
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.bookTickets(404L, new BookTicketsRequest(1), "user@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMyBookings_returnsUserBookings() {
        User user = sampleUser(1L, "user@example.com");
        Event event = sampleEvent(10L, LocalDateTime.now().plusDays(5), 10);
        Booking booking = Booking.builder()
                .id(5L)
                .user(user)
                .event(event)
                .tickets(2)
                .totalPrice(new BigDecimal("100.00"))
                .bookedAt(LocalDateTime.now())
                .status(BookingStatus.CONFIRMED)
                .build();
        when(bookingRepository.findByUserEmailIgnoreCaseOrderByBookedAtDesc("user@example.com"))
                .thenReturn(List.of(booking));

        List<BookingResponse> results = bookingService.getMyBookings("user@example.com");

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().eventCode()).isEqualTo("EVT-100");
    }

    @Test
    void cancelBooking_byOwnerBeforeEvent_marksCancelledAndReturnsSeats() {
        User user = sampleUser(1L, "user@example.com");
        Event event = sampleEvent(10L, LocalDateTime.now().plusDays(2), 10);
        Booking booking = Booking.builder()
                .id(5L)
                .user(user)
                .event(event)
                .tickets(4)
                .totalPrice(new BigDecimal("200.00"))
                .bookedAt(LocalDateTime.now().minusDays(1))
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(booking)).thenReturn(booking);

        BookingResponse response = bookingService.cancelBooking(5L, "user@example.com");

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(event.getSeatsAvailable()).isEqualTo(14);
        verify(eventRepository).save(event);
    }

    @Test
    void cancelBooking_byDifferentUser_throwsAccessDenied() {
        User owner = sampleUser(1L, "owner@example.com");
        Event event = sampleEvent(10L, LocalDateTime.now().plusDays(2), 10);
        Booking booking = Booking.builder()
                .id(5L)
                .user(owner)
                .event(event)
                .tickets(2)
                .totalPrice(new BigDecimal("100.00"))
                .bookedAt(LocalDateTime.now())
                .status(BookingStatus.CONFIRMED)
                .build();
        when(bookingRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(5L, "other@example.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void cancelBooking_alreadyCancelled_throwsBadRequest() {
        User owner = sampleUser(1L, "owner@example.com");
        Event event = sampleEvent(10L, LocalDateTime.now().plusDays(2), 10);
        Booking booking = Booking.builder()
                .id(5L)
                .user(owner)
                .event(event)
                .tickets(2)
                .totalPrice(new BigDecimal("100.00"))
                .bookedAt(LocalDateTime.now())
                .status(BookingStatus.CANCELLED)
                .build();
        when(bookingRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(5L, "owner@example.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already cancelled");
    }

    @Test
    void cancelBooking_afterEventStarted_throwsBadRequest() {
        User owner = sampleUser(1L, "owner@example.com");
        Event startedEvent = sampleEvent(10L, LocalDateTime.now().minusMinutes(5), 10);
        Booking booking = Booking.builder()
                .id(5L)
                .user(owner)
                .event(startedEvent)
                .tickets(2)
                .totalPrice(new BigDecimal("100.00"))
                .bookedAt(LocalDateTime.now().minusDays(1))
                .status(BookingStatus.CONFIRMED)
                .build();
        when(bookingRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(5L, "owner@example.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("started");
    }
}
