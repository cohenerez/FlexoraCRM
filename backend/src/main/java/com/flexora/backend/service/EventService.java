package com.flexora.backend.service;

import java.util.List;
import java.util.Optional;

import com.flexora.backend.dto.EventDTO;
import com.flexora.backend.model.Event;

public interface EventService {

    List<Event> findAll();

    Optional<Event> getById(Long id);

    Event save(Event event);

    Optional<Event> update(Long id, Event changes);

    boolean delete(Long id);

    /** The entity plus the live counts the event screens need. */
    Optional<EventDTO> getWithCounts(Long id);

    List<EventDTO> findAllWithCounts();
}
