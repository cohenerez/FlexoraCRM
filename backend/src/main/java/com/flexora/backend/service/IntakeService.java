package com.flexora.backend.service;

import java.util.List;

import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.dto.IntakeSubmissionDTO;
import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.model.ParticipantSource;

public interface IntakeService {

    IntakeSubmissionDTO submit(IntakeLead lead);


    boolean record(ParticipantSource source, String externalId, String rawPayload);

    List<IntakeSubmissionDTO> list(IntakeStatus status);

    long pendingCount();

    IntakeSubmissionDTO createParticipant(Long submissionId, ParticipantDTO overrides);

    IntakeSubmissionDTO applyToParticipant(Long submissionId, Long participantId);

    IntakeSubmissionDTO dismiss(Long submissionId);
}
