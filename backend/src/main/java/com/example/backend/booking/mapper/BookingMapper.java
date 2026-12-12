package com.example.backend.booking.mapper;

import com.example.backend.booking.dto.BookingResponse;
import com.example.backend.booking.model.Booking;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getEvent().getId(),
                booking.getEvent().getEventCode(),
                booking.getEvent().getName(),
                booking.getEvent().getVenue(),
                booking.getEvent().getEventDateTime(),
                booking.getTickets(),
                booking.getTotalPrice(),
                booking.getBookedAt(),
                booking.getStatus()
        );
    }
}
