package com.flexora.backend.service.serviceImpl;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Optional;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.mapper.ParticipantMapper;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.model.MatchPreferences;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.model.ParticipantStatus;
import com.flexora.backend.model.PairingStatus;
import com.flexora.backend.model.Event;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.repository.spec.ParticipantSpecifications;
import com.flexora.backend.service.ParticipantService;

@Service
@Transactional
public class ParticipantServiceImpl implements ParticipantService {


    private static final Set<ParticipantStatus> NEVER_INVITE =
            EnumSet.of(ParticipantStatus.PAUSED, ParticipantStatus.BLOCKED);

    private final ParticipantRepository participantRepository;
    private final InvitationRepository invitationRepository;
    private final PairingRepository pairingRepository;
    private final EventRepository eventRepository;
    private final ParticipantMapper participantMapper;


    private static final List<PairingStatus> MET_BY_PAIRING =
            List.of(PairingStatus.MET, PairingStatus.CONTINUING);

    public ParticipantServiceImpl(ParticipantRepository participantRepository,
                                  InvitationRepository invitationRepository,
                                  PairingRepository pairingRepository,
                                  EventRepository eventRepository,
                                  ParticipantMapper participantMapper) {
        this.participantRepository = participantRepository;
        this.invitationRepository = invitationRepository;
        this.pairingRepository = pairingRepository;
        this.eventRepository = eventRepository;
        this.participantMapper = participantMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParticipantDTO> findEventCandidates(Long eventId,
                                                    String text,
                                                    Gender gender,
                                                    String city,
                                                    Integer ageMin,
                                                    Integer ageMax) {
        List<Long> guestIds = invitationRepository.findByEventIdOrderByInvitedAtAsc(eventId).stream()
                .map(invitation -> invitation.getParticipant().getId())
                .distinct()
                .toList();


        Event event = eventRepository.findById(eventId).orElse(null);
        Integer effectiveAgeMin = ageMin != null ? ageMin
                : (event == null ? null : event.getTargetAgeMin());
        Integer effectiveAgeMax = ageMax != null ? ageMax
                : (event == null ? null : event.getTargetAgeMax());

        Specification<Participant> spec =
                buildSpec(text, ParticipantStatus.ACTIVE, gender, city, effectiveAgeMin, effectiveAgeMax)
                        .and(ParticipantSpecifications.statusNotIn(NEVER_INVITE))
                        .and(ParticipantSpecifications.excludeIds(guestIds));

        List<ParticipantDTO> candidates = participantRepository.findAll(spec).stream()
                .map(participantMapper::toDto)
                .collect(Collectors.toList());


        if (guestIds.isEmpty()) {
            candidates.forEach(candidate -> candidate.setMetGuests(0L));
            return candidates;
        }


        Map<Long, Set<Long>> metGuestsByCandidate = new HashMap<>();

        for (Object[] row : invitationRepository.findGuestsAlreadyMetPairs(
                eventId, guestIds, InvitationStatus.ATTENDED)) {
            metGuestsByCandidate
                    .computeIfAbsent(((Number) row[0]).longValue(), key -> new HashSet<>())
                    .add(((Number) row[1]).longValue());
        }

        Set<Long> guestIdSet = new HashSet<>(guestIds);
        for (Object[] row : pairingRepository.findMetPairsCrossing(guestIds, MET_BY_PAIRING)) {
            long first = ((Number) row[0]).longValue();
            long second = ((Number) row[1]).longValue();
            long guest = guestIdSet.contains(first) ? first : second;
            long candidateId = guest == first ? second : first;
            metGuestsByCandidate
                    .computeIfAbsent(candidateId, key -> new HashSet<>())
                    .add(guest);
        }

        candidates.forEach(candidate -> candidate.setMetGuests(
                (long) metGuestsByCandidate.getOrDefault(candidate.getId(), Set.of()).size()));

        return candidates;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Participant> findAll() {
        return participantRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Participant> getById(Long id) {
        return participantRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Participant> findByPhone(String phone) {
        return participantRepository.findByPhone(phone);
    }

    @Override
    public Participant save(Participant participant) {
        applyDefaults(participant);
        requireFields(participant);
        if (participantRepository.existsByPhone(participant.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A participant with this phone number already exists");
        }
        return participantRepository.save(participant);
    }


    private void applyDefaults(Participant participant) {
        if (participant.getPreferences() == null) {
            participant.setPreferences(new MatchPreferences());
        }
        if (participant.getStatus() == null) {
            participant.setStatus(ParticipantStatus.LEAD);
        }
        if (participant.getSource() == null) {
            participant.setSource(ParticipantSource.MANUAL);
        }
    }

    private void requireFields(Participant participant) {
        if (isBlank(participant.getFirstName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "firstName is required");
        }
        if (isBlank(participant.getPhone())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "phone is required");
        }
        if (participant.getGender() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "gender is required");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public Optional<Participant> update(Long id, Participant changes) {
        return participantRepository.findById(id).map(existing -> {
            if (changes.getPhone() != null && !changes.getPhone().equals(existing.getPhone())
                    && participantRepository.existsByPhone(changes.getPhone())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A participant with this phone number already exists");
            }
            copyInto(existing, changes);
            return participantRepository.save(existing);
        });
    }

    private void copyInto(Participant target, Participant changes) {
        if (changes.getFirstName() != null) target.setFirstName(changes.getFirstName());
        if (changes.getLastName() != null) target.setLastName(changes.getLastName());
        if (changes.getPhone() != null) target.setPhone(changes.getPhone());
        if (changes.getEmail() != null) target.setEmail(changes.getEmail());
        if (changes.getGender() != null) target.setGender(changes.getGender());
        if (changes.getBirthDate() != null) target.setBirthDate(changes.getBirthDate());
        if (changes.getCity() != null) target.setCity(changes.getCity());
        if (changes.getStatus() != null) target.setStatus(changes.getStatus());
        if (changes.getSource() != null) target.setSource(changes.getSource());
        if (changes.getNotes() != null) target.setNotes(changes.getNotes());
        if (changes.getPreferences() != null) target.setPreferences(changes.getPreferences());
        target.setMarketingConsent(changes.isMarketingConsent());
    }

    @Override
    public boolean delete(Long id) {
        if (!participantRepository.existsById(id)) {
            return false;
        }
        participantRepository.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Participant> search(String text,
                                    ParticipantStatus status,
                                    Gender gender,
                                    String city,
                                    Integer ageMin,
                                    Integer ageMax) {
        return participantRepository.findAll(buildSpec(text, status, gender, city, ageMin, ageMax));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParticipantDTO> findAlreadyMet(Long participantId) {
        Set<Long> ids = alreadyMetIds(participantId);
        if (ids.isEmpty()) {
            return List.of();
        }
        return participantRepository.findAllById(ids).stream()
                .map(participantMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Participant> findCandidatesNotYetMet(Long participantId,
                                                     ParticipantStatus status,
                                                     Gender gender,
                                                     Integer ageMin,
                                                     Integer ageMax) {
        if (status != null && NEVER_INVITE.contains(status)) {
            return List.of();
        }

        List<Long> exclude = new ArrayList<>(alreadyMetIds(participantId));
        exclude.add(participantId);

        ParticipantStatus effectiveStatus = status != null ? status : ParticipantStatus.ACTIVE;

        Specification<Participant> spec = buildSpec(null, effectiveStatus, gender, null, ageMin, ageMax)
                .and(ParticipantSpecifications.statusNotIn(NEVER_INVITE))
                .and(ParticipantSpecifications.excludeIds(exclude));

        return participantRepository.findAll(spec);
    }


    private Set<Long> alreadyMetIds(Long participantId) {
        Set<Long> ids = new HashSet<>(
                invitationRepository.findParticipantIdsAlreadyMet(participantId, InvitationStatus.ATTENDED));
        ids.addAll(pairingRepository.findParticipantIdsAlreadyMet(participantId, MET_BY_PAIRING));
        return ids;
    }

    private Specification<Participant> buildSpec(String text,
                                                 ParticipantStatus status,
                                                 Gender gender,
                                                 String city,
                                                 Integer ageMin,
                                                 Integer ageMax) {
        return Specification.allOf(
                ParticipantSpecifications.textSearch(text),
                ParticipantSpecifications.hasStatus(status),
                ParticipantSpecifications.hasGender(gender),
                ParticipantSpecifications.cityContains(city),
                ParticipantSpecifications.ageAtLeast(ageMin),
                ParticipantSpecifications.ageAtMost(ageMax));
    }
}
