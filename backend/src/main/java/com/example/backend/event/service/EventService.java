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
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;

    @Transactional
    public EventResponse createEvent(EventRequest request) {
        String normalizedCode = eventMapper.normalizeEventCode(request.eventCode());
        if (eventRepository.existsByEventCodeIgnoreCase(normalizedCode)) {
            throw new DuplicateResourceException("Event code already exists: " + normalizedCode);
        }

        Event entity = eventMapper.toEntity(request);
        Event saved = eventRepository.save(entity);
        log.info("Created event id={} eventCode={}", saved.getId(), saved.getEventCode());
        return eventMapper.toResponse(saved);
    }

    @Transactional
    public EventResponse updateEvent(Long id, EventRequest request) {
        Event existing = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));

        String normalizedCode = eventMapper.normalizeEventCode(request.eventCode());
        if (eventRepository.existsByEventCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new DuplicateResourceException("Event code already exists: " + normalizedCode);
        }

        eventMapper.updateEntity(existing, request);
        Event updated = eventRepository.save(existing);
        log.info("Updated event id={} eventCode={}", updated.getId(), updated.getEventCode());
        return eventMapper.toResponse(updated);
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event existing = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        eventRepository.delete(existing);
        log.info("Deleted event id={} eventCode={}", existing.getId(), existing.getEventCode());
    }

    @Transactional
    public EventResponse addSeats(Long id, AddSeatsRequest request) {
        if (request == null || request.seats() == null || request.seats() <= 0) {
            throw new BadRequestException("Seats to add must be a positive whole number");
        }

        Event existing = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));

        int currentSeats = existing.getSeatsAvailable();
        int updatedSeats;
        try {
            updatedSeats = Math.addExact(currentSeats, request.seats());
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Adding seats exceeds maximum allowed seat capacity");
        }

        existing.setSeatsAvailable(updatedSeats);
        Event saved = eventRepository.save(existing);
        log.info("Added {} seat(s) to event id={}, new seatsAvailable={}",
                request.seats(), saved.getId(), saved.getSeatsAvailable());
        return eventMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getUpcomingEvents() {
        return eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(LocalDateTime.now())
                .stream()
                .map(eventMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEvents(
            String name,
            String venue,
            EventCategory category,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must be before or equal to endDate");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice must be less than or equal to maxPrice");
        }

        Specification<Event> spec = buildSearchSpecification(name, venue, category, startDate, endDate, minPrice, maxPrice);
        return eventRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "eventDateTime"))
                .stream()
                .map(eventMapper::toResponse)
                .toList();
    }

    private Specification<Event> buildSearchSpecification(
            String name,
            String venue,
            EventCategory category,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(name)) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + name.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (StringUtils.hasText(venue)) {
                predicates.add(cb.like(cb.lower(root.get("venue")), "%" + venue.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("eventDateTime"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("eventDateTime"), endDate));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("ticketPrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("ticketPrice"), maxPrice));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
