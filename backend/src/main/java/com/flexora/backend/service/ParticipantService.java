package com.flexora.backend.service;

import java.util.List;
import java.util.Optional;

import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantStatus;

public interface ParticipantService {

    List<Participant> findAll();

    Optional<Participant> getById(Long id);

    Optional<Participant> findByPhone(String phone);

    Participant save(Participant participant);

    Optional<Participant> update(Long id, Participant changes);

    boolean delete(Long id);

    /** Any argument may be null, meaning "do not filter on this". */
    List<Participant> search(String text,
                             ParticipantStatus status,
                             Gender gender,
                             String city,
                             Integer ageMin,
                             Integer ageMax);

    /**
     * People who could still be added to this event: eligible, not already on the
     * guest list, each carrying how many of the current guests they have met.
     */
    List<ParticipantDTO> findEventCandidates(Long eventId,
                                             String text,
                                             Gender gender,
                                             String city,
                                             Integer ageMin,
                                             Integer ageMax);

    /** Everyone this participant has already attended an event with. */
    List<ParticipantDTO> findAlreadyMet(Long participantId);

    /** Candidates for an event, with everyone this participant already met removed. */
    List<Participant> findCandidatesNotYetMet(Long participantId,
                                              ParticipantStatus status,
                                              Gender gender,
                                              Integer ageMin,
                                              Integer ageMax);
}
