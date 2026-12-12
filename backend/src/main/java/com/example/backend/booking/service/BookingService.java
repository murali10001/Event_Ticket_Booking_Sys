package com.example.backend.booking.service;

import com.example.backend.booking.dto.BookTicketsRequest;
import com.example.backend.booking.dto.BookingResponse;
import com.example.backend.booking.mapper.BookingMapper;
import com.example.backend.booking.model.Booking;
import com.example.backend.booking.model.BookingStatus;
import com.example.backend.booking.repository.BookingRepository;
import com.example.backend.event.model.Event;
import com.example.backend.event.repository.EventRepository;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final BookingMapper bookingMapper;

    @Transactional
    public BookingResponse bookTickets(Long eventId, BookTicketsRequest request, String userEmail) {
        if (request == null || request.tickets() == null || request.tickets() < 1) {
            throw new BadRequestException("Ticket count must be a whole number of at least 1");
        }

        User user = userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        LocalDateTime now = LocalDateTime.now();
        if (!event.getEventDateTime().isAfter(now)) {
            throw new BadRequestException("Cannot book tickets for a past or already started event");
        }

        int requestedTickets = request.tickets();
        if (requestedTickets > event.getSeatsAvailable()) {
            throw new BadRequestException("Not enough seats available for event: " + event.getEventCode());
        }

        event.setSeatsAvailable(event.getSeatsAvailable() - requestedTickets);
        eventRepository.save(event);

        BigDecimal totalPrice = event.getTicketPrice().multiply(BigDecimal.valueOf(requestedTickets));
        Booking booking = Booking.builder()
                .user(user)
                .event(event)
                .tickets(requestedTickets)
                .totalPrice(totalPrice)
                .bookedAt(now)
                .status(BookingStatus.CONFIRMED)
                .build();

        Booking saved = bookingRepository.save(booking);
        log.info("Created booking id={} user={} eventId={} tickets={} totalPrice={}",
                saved.getId(), user.getEmail(), event.getId(), requestedTickets, totalPrice);
        return bookingMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(String userEmail) {
        return bookingRepository.findByUserEmailIgnoreCaseOrderByBookedAtDesc(userEmail)
                .stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new AccessDeniedException("You can only cancel your own bookings");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking is already cancelled");
        }

        Event event = booking.getEvent();
        if (!event.getEventDateTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Cannot cancel a booking after the event has started");
        }

        Event lockedEvent = eventRepository.findByIdForUpdate(event.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + event.getId()));
        lockedEvent.setSeatsAvailable(lockedEvent.getSeatsAvailable() + booking.getTickets());
        eventRepository.save(lockedEvent);

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);
        log.info("Cancelled booking id={} user={} returnedSeats={}",
                saved.getId(), userEmail, booking.getTickets());
        return bookingMapper.toResponse(saved);
    }
}
