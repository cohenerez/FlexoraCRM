package com.flexora.backend.service;

import java.util.List;

import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.dto.IntakeSubmissionDTO;
import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.model.IntakeStatus;

public interface IntakeService {

    /** Takes a lead from any source and decides what becomes of it. */
    IntakeSubmissionDTO submit(IntakeLead lead);

    List<IntakeSubmissionDTO> list(IntakeStatus status);

    long pendingCount();

    /** Create a participant from a submission, with whatever Efrat filled in. */
    IntakeSubmissionDTO createParticipant(Long submissionId, ParticipantDTO overrides);

    /** Apply the submission to someone already in the book. */
    IntakeSubmissionDTO applyToParticipant(Long submissionId, Long participantId);

    IntakeSubmissionDTO dismiss(Long submissionId);
}
