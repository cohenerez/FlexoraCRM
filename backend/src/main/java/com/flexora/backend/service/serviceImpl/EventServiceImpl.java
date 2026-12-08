package com.flexora.backend.service.serviceImpl;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.EventDTO;
import com.flexora.backend.mapper.EventMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.EventStatus;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.service.EventService;

@Service
@Transactional
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final InvitationRepository invitationRepository;
    private final EventMapper eventMapper;

    public EventServiceImpl(EventRepository eventRepository,
                            InvitationRepository invitationRepository,
                            EventMapper eventMapper) {
        this.eventRepository = eventRepository;
        this.invitationRepository = invitationRepository;
        this.eventMapper = eventMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Event> findAll() {
        return eventRepository.findAllByOrderByStartsAtDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Event> getById(Long id) {
        return eventRepository.findById(id);
    }

    @Override
    public Event save(Event event) {
        if (event.getStatus() == null) {
            event.setStatus(EventStatus.DRAFT);
        }
        if (event.getTitle() == null || event.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title is required");
        }
        if (event.getStartsAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startsAt is required");
        }
        return eventRepository.save(event);
    }

    @Override
    public Optional<Event> update(Long id, Event changes) {
        return eventRepository.findById(id).map(existing -> {
            if (changes.getTitle() != null) existing.setTitle(changes.getTitle());
            if (changes.getStartsAt() != null) existing.setStartsAt(changes.getStartsAt());
            if (changes.getLocation() != null) existing.setLocation(changes.getLocation());
            if (changes.getCapacity() != null) existing.setCapacity(changes.getCapacity());
            if (changes.getTargetAgeMin() != null) existing.setTargetAgeMin(changes.getTargetAgeMin());
            if (changes.getTargetAgeMax() != null) existing.setTargetAgeMax(changes.getTargetAgeMax());
            if (changes.getPrice() != null) existing.setPrice(changes.getPrice());
            if (changes.getStatus() != null) existing.setStatus(changes.getStatus());
            if (changes.getNotes() != null) existing.setNotes(changes.getNotes());
            return eventRepository.save(existing);
        });
    }

    @Override
    public boolean delete(Long id) {
        if (!eventRepository.existsById(id)) {
            return false;
        }
        eventRepository.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EventDTO> getWithCounts(Long id) {
        return eventRepository.findById(id).map(this::withCounts);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventDTO> findAllWithCounts() {
        return eventRepository.findAllByOrderByStartsAtDesc().stream()
                .map(this::withCounts)
                .toList();
    }

    private EventDTO withCounts(Event event) {
        EventDTO dto = eventMapper.toDto(event);
        long confirmed = invitationRepository.countByEventIdAndStatus(event.getId(), InvitationStatus.CONFIRMED);
        long attended = invitationRepository.countByEventIdAndStatus(event.getId(), InvitationStatus.ATTENDED);
        dto.setConfirmedCount(confirmed);
        dto.setAttendedCount(attended);
        dto.setSeatsLeft(event.getCapacity() == null ? null : event.getCapacity() - confirmed);
        return dto;
    }
}
