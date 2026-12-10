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
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.repository.spec.ParticipantSpecifications;
import com.flexora.backend.service.ParticipantService;

@Service
@Transactional
public class ParticipantServiceImpl implements ParticipantService {

    /**
     * PAUSED means the person asked to stop being invited and BLOCKED means they
     * must never be contacted again. Neither is ever a candidate, no matter what
     * the caller asks for, because getting this wrong is not a display bug — it
     * is an invitation landing on someone who asked you to stop.
     */
    private static final Set<ParticipantStatus> NEVER_INVITE =
            EnumSet.of(ParticipantStatus.PAUSED, ParticipantStatus.BLOCKED);

    private final ParticipantRepository participantRepository;
    private final InvitationRepository invitationRepository;
    private final PairingRepository pairingRepository;
    private final ParticipantMapper participantMapper;

    /**
     * Pairing states that mean the two actually met. CLOSED is absent on
     * purpose: a match can be closed because it never happened.
     */
    private static final List<PairingStatus> MET_BY_PAIRING =
            List.of(PairingStatus.MET, PairingStatus.CONTINUING);

    public ParticipantServiceImpl(ParticipantRepository participantRepository,
                                  InvitationRepository invitationRepository,
                                  PairingRepository pairingRepository,
                                  ParticipantMapper participantMapper) {
        this.participantRepository = participantRepository;
        this.invitationRepository = invitationRepository;
        this.pairingRepository = pairingRepository;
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

        Specification<Participant> spec =
                buildSpec(text, ParticipantStatus.ACTIVE, gender, city, ageMin, ageMax)
                        .and(ParticipantSpecifications.statusNotIn(NEVER_INVITE))
                        .and(ParticipantSpecifications.excludeIds(guestIds));

        List<ParticipantDTO> candidates = participantRepository.findAll(spec).stream()
                .map(participantMapper::toDto)
                .collect(Collectors.toList());

        // An empty guest list means nobody can have met anybody on it, and an
        // empty IN (...) is not valid SQL, so the query is skipped entirely.
        if (guestIds.isEmpty()) {
            candidates.forEach(candidate -> candidate.setMetGuests(0L));
            return candidates;
        }

        // candidate -> the guests they have already met, from either source.
        // A set, not a tally: two people who both attended an evening and were
        // also matched privately have met once, not twice.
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
        // Phone is the natural key, so a clash is a real conflict and not a 500.
        if (participantRepository.existsByPhone(participant.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A participant with this phone number already exists");
        }
        return participantRepository.save(participant);
    }

    /**
     * The entity's field initialisers are overwritten by the mapper whenever the
     * incoming DTO leaves a field out, so the defaults have to be re-applied here
     * rather than relied on.
     */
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

    /** Missing required fields are the caller's mistake, so 400 rather than 500. */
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

        // Unscreened leads are not offered unless they are asked for by name.
        ParticipantStatus effectiveStatus = status != null ? status : ParticipantStatus.ACTIVE;

        Specification<Participant> spec = buildSpec(null, effectiveStatus, gender, null, ageMin, ageMax)
                .and(ParticipantSpecifications.statusNotIn(NEVER_INVITE))
                .and(ParticipantSpecifications.excludeIds(exclude));

        return participantRepository.findAll(spec);
    }

    /**
     * Everyone this person has already met, from both routes: a group evening
     * they both attended, and a pairing that reached a meeting.
     */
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
