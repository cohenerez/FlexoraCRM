package com.flexora.backend.service.serviceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.PairingDTO;
import com.flexora.backend.dto.PairingRequest;
import com.flexora.backend.mapper.PairingMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Pairing;
import com.flexora.backend.model.PairingOrigin;
import com.flexora.backend.model.PairingStatus;
import com.flexora.backend.model.Participant;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.service.PairingService;

@Service
@Transactional
public class PairingServiceImpl implements PairingService {

    private final PairingRepository pairingRepository;
    private final ParticipantRepository participantRepository;
    private final EventRepository eventRepository;
    private final PairingMapper pairingMapper;

    public PairingServiceImpl(PairingRepository pairingRepository,
                              ParticipantRepository participantRepository,
                              EventRepository eventRepository,
                              PairingMapper pairingMapper) {
        this.pairingRepository = pairingRepository;
        this.participantRepository = participantRepository;
        this.eventRepository = eventRepository;
        this.pairingMapper = pairingMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PairingDTO> findAll(PairingStatus status) {
        List<Pairing> pairings = status == null
                ? pairingRepository.findAll()
                : pairingRepository.findByStatusOrderByCreatedAtDesc(status);
        return pairings.stream().map(pairingMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PairingDTO get(Long id) {
        return pairingMapper.toDto(require(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PairingDTO> findByParticipant(Long participantId) {
        return pairingRepository.findByParticipant(participantId).stream()
                .map(pairingMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PairingDTO> findByEvent(Long eventId) {
        return pairingRepository.findBySourceEventIdOrderByCreatedAtDesc(eventId).stream()
                .map(pairingMapper::toDto)
                .toList();
    }

    @Override
    public PairingDTO create(PairingRequest request) {
        if (request == null || request.getParticipantAId() == null || request.getParticipantBId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Two participants are required");
        }
        if (request.getParticipantAId().equals(request.getParticipantBId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A participant cannot be paired with themselves");
        }

        // One pair is one row whichever way round it arrives.
        long lowId = Math.min(request.getParticipantAId(), request.getParticipantBId());
        long highId = Math.max(request.getParticipantAId(), request.getParticipantBId());

        // A second attempt at the same couple is allowed once the first is
        // closed - people do try again - but two open ones would just be a
        // duplicate on the screen.
        Optional<Pairing> open = pairingRepository.findOpenBetween(lowId, highId, PairingStatus.CLOSED);
        if (open.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "These two already have an open pairing");
        }

        Pairing pairing = new Pairing();
        pairing.setParticipantA(requireParticipant(lowId));
        pairing.setParticipantB(requireParticipant(highId));
        pairing.setStatus(request.getStatus() == null ? PairingStatus.SUGGESTED : request.getStatus());
        pairing.setOrigin(request.getOrigin() == null ? PairingOrigin.MATCHMAKER : request.getOrigin());
        pairing.setSourceEvent(resolveEvent(request.getSourceEventId()));
        pairing.setMetOn(request.getMetOn());
        pairing.setNotes(request.getNotes());
        stampDetailsShared(pairing);

        return pairingMapper.toDto(pairingRepository.save(pairing));
    }

    @Override
    public PairingDTO update(Long id, PairingRequest request) {
        Pairing pairing = require(id);
        if (request == null) {
            return pairingMapper.toDto(pairing);
        }

        if (request.getStatus() != null) {
            pairing.setStatus(request.getStatus());
        }
        if (request.getOrigin() != null) {
            pairing.setOrigin(request.getOrigin());
        }
        if (request.getSourceEventId() != null) {
            pairing.setSourceEvent(resolveEvent(request.getSourceEventId()));
        }
        if (request.getMetOn() != null) {
            pairing.setMetOn(request.getMetOn());
        }
        if (request.getNotes() != null) {
            pairing.setNotes(request.getNotes());
        }
        stampDetailsShared(pairing);

        return pairingMapper.toDto(pairingRepository.save(pairing));
    }

    @Override
    public PairingDTO shareDetails(Long id) {
        Pairing pairing = require(id);
        if (pairing.getStatus() == PairingStatus.SUGGESTED) {
            pairing.setStatus(PairingStatus.DETAILS_SHARED);
        }
        if (pairing.getDetailsSharedAt() == null) {
            pairing.setDetailsSharedAt(LocalDateTime.now());
        }
        return pairingMapper.toDto(pairingRepository.save(pairing));
    }

    @Override
    public boolean delete(Long id) {
        if (!pairingRepository.existsById(id)) {
            return false;
        }
        pairingRepository.deleteById(id);
        return true;
    }

    /**
     * The moment details were handed over is recorded once and never moved.
     * Reaching any later status implies it happened, so a status jumped
     * straight to MET still leaves a date behind.
     */
    private void stampDetailsShared(Pairing pairing) {
        if (pairing.getDetailsSharedAt() == null && pairing.getStatus() != PairingStatus.SUGGESTED) {
            pairing.setDetailsSharedAt(LocalDateTime.now());
        }
    }

    private Pairing require(Long id) {
        return pairingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pairing not found"));
    }

    private Participant requireParticipant(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant not found"));
    }

    private Event resolveEvent(Long eventId) {
        if (eventId == null) {
            return null;
        }
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }
}
