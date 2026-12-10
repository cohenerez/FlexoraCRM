package com.flexora.backend.service.serviceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.InvitationDTO;
import com.flexora.backend.dto.MetPairDTO;
import com.flexora.backend.mapper.InvitationMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Invitation;
import com.flexora.backend.model.InvitationChannel;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.model.PairingStatus;
import com.flexora.backend.model.Participant;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.service.InvitationService;

@Service
@Transactional
public class InvitationServiceImpl implements InvitationService {

    private final InvitationRepository invitationRepository;
    private final EventRepository eventRepository;
    private final ParticipantRepository participantRepository;
    private final PairingRepository pairingRepository;
    private final InvitationMapper invitationMapper;

    /** Pairing states that mean the two actually met. */
    private static final List<PairingStatus> MET_BY_PAIRING =
            List.of(PairingStatus.MET, PairingStatus.CONTINUING);

    public InvitationServiceImpl(InvitationRepository invitationRepository,
                                 EventRepository eventRepository,
                                 ParticipantRepository participantRepository,
                                 PairingRepository pairingRepository,
                                 InvitationMapper invitationMapper) {
        this.invitationRepository = invitationRepository;
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
        this.pairingRepository = pairingRepository;
        this.invitationMapper = invitationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvitationDTO> findByEvent(Long eventId) {
        return invitationRepository.findByEventIdOrderByInvitedAtAsc(eventId).stream()
                .map(invitationMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvitationDTO> findByParticipant(Long participantId) {
        return invitationRepository.findByParticipantIdOrderByInvitedAtDesc(participantId).stream()
                .map(invitationMapper::toDto)
                .toList();
    }

    @Override
    public InvitationDTO invite(Long eventId, Long participantId, InvitationChannel channel) {
        return invitationMapper.toDto(createInvitation(loadEvent(eventId), participantId, channel));
    }

    @Override
    public List<InvitationDTO> inviteMany(Long eventId, List<Long> participantIds, InvitationChannel channel) {
        if (participantIds == null || participantIds.isEmpty()) {
            return List.of();
        }
        Event event = loadEvent(eventId);
        List<InvitationDTO> created = new ArrayList<>();
        for (Long participantId : Set.copyOf(participantIds)) {
            // Re-inviting someone already on the list is a no-op, not an error:
            // the screen sends the whole selection every time.
            if (invitationRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
                continue;
            }
            created.add(invitationMapper.toDto(createInvitation(event, participantId, channel)));
        }
        return created;
    }

    private Invitation createInvitation(Event event, Long participantId, InvitationChannel channel) {
        if (invitationRepository.existsByParticipantIdAndEventId(participantId, event.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This participant is already on the list for this event");
        }
        Participant participant = participantRepository.findById(participantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant not found"));

        Invitation invitation = new Invitation();
        invitation.setEvent(event);
        invitation.setParticipant(participant);
        invitation.setChannel(channel);
        invitation.setStatus(InvitationStatus.INVITED);
        return invitationRepository.save(invitation);
    }

    @Override
    public InvitationDTO updateStatus(Long invitationId, InvitationStatus status) {
        Invitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));

        if (status == InvitationStatus.CONFIRMED && invitation.getStatus() != InvitationStatus.CONFIRMED) {
            assertSeatAvailable(invitation.getEvent());
        }

        invitation.setStatus(status);
        if (status != InvitationStatus.INVITED) {
            invitation.setRespondedAt(LocalDateTime.now());
        }
        return invitationMapper.toDto(invitationRepository.save(invitation));
    }

    private void assertSeatAvailable(Event event) {
        if (event.getCapacity() == null) {
            return;
        }
        long confirmed = invitationRepository.countByEventIdAndStatus(event.getId(), InvitationStatus.CONFIRMED);
        if (confirmed >= event.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The event is full. Move someone to the waiting list first.");
        }
    }

    @Override
    public boolean delete(Long invitationId) {
        if (!invitationRepository.existsById(invitationId)) {
            return false;
        }
        invitationRepository.deleteById(invitationId);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MetPairDTO> findMetPairs(Long eventId) {
        List<Invitation> guestList = invitationRepository.findByEventIdOrderByInvitedAtAsc(eventId);
        if (guestList.size() < 2) {
            return List.of();
        }

        Map<Long, String> namesById = new HashMap<>();
        for (Invitation invitation : guestList) {
            namesById.put(invitation.getParticipant().getId(), invitation.getParticipant().getFullName());
        }

        // Keyed by the ordered pair so a couple who both attended an evening AND
        // were matched privately appears once, carrying both facts.
        Map<List<Long>, MetPairDTO> byPair = new LinkedHashMap<>();

        for (Object[] row : invitationRepository.findMetPairsAmong(
                eventId, namesById.keySet(), InvitationStatus.ATTENDED)) {
            Long firstId = ((Number) row[0]).longValue();
            Long secondId = ((Number) row[1]).longValue();
            long shared = ((Number) row[2]).longValue();
            byPair.put(List.of(firstId, secondId),
                    new MetPairDTO(firstId, namesById.get(firstId),
                                   secondId, namesById.get(secondId), shared, false));
        }

        for (Object[] row : pairingRepository.findMetPairsAmong(
                namesById.keySet(), MET_BY_PAIRING)) {
            Long firstId = ((Number) row[0]).longValue();
            Long secondId = ((Number) row[1]).longValue();
            List<Long> key = List.of(firstId, secondId);
            MetPairDTO existing = byPair.get(key);
            long shared = existing == null ? 0L : existing.sharedEvents();
            byPair.put(key, new MetPairDTO(firstId, namesById.get(firstId),
                                           secondId, namesById.get(secondId), shared, true));
        }

        return List.copyOf(byPair.values());
    }

    private Event loadEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }
}
