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

    List<Participant> search(String text,
                             ParticipantStatus status,
                             Gender gender,
                             String city,
                             Integer ageMin,
                             Integer ageMax);


    List<ParticipantDTO> findEventCandidates(Long eventId,
                                             String text,
                                             Gender gender,
                                             String city,
                                             Integer ageMin,
                                             Integer ageMax);

    List<ParticipantDTO> findAlreadyMet(Long participantId);

    List<Participant> findCandidatesNotYetMet(Long participantId,
                                              ParticipantStatus status,
                                              Gender gender,
                                              Integer ageMin,
                                              Integer ageMax);
}
