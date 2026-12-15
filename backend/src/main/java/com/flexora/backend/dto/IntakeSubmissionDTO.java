package com.flexora.backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.flexora.backend.model.Gender;
import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.model.ParticipantSource;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class IntakeSubmissionDTO {

    private Long id;
    private ParticipantSource source;
    private String externalId;
    private LocalDateTime receivedAt;

    private String firstName;
    private String lastName;
    private String phoneRaw;
    private String phone;
    private String email;
    private Gender gender;
    private LocalDate birthDate;
    private String city;
    private boolean marketingConsent;

    private IntakeStatus status;
    private String reason;
    private Long participantId;
    private LocalDateTime resolvedAt;
    private int attempts;
    private LocalDateTime lastAttemptAt;
    private String lastError;

    /** Filled in for the review screen when the lead looks like someone we have. */
    private Long matchedParticipantId;
    private String matchedParticipantName;
    private String matchedParticipantPhone;
    private String matchedParticipantEmail;
    private String matchedParticipantCity;
}
