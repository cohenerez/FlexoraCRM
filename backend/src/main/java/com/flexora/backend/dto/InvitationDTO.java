package com.flexora.backend.dto;

import java.time.LocalDateTime;

import com.flexora.backend.model.Gender;
import com.flexora.backend.model.InvitationChannel;
import com.flexora.backend.model.InvitationStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InvitationDTO {

    private Long id;
    private InvitationStatus status;
    private InvitationChannel channel;
    private LocalDateTime invitedAt;
    private LocalDateTime respondedAt;
    private String notes;

    private Long participantId;
    private String participantName;
    private String participantPhone;
    /** Needed on the guest list so a bulk send can show who agreed to be contacted. */
    private boolean participantMarketingConsent;

    /** When the carrier took this guest's message; null means it never went. */
    private LocalDateTime smsSentAt;

    /** Why it did not go, when it did not. A kosher handset shows up here. */
    private String smsError;
    private Integer participantAge;
    private Gender participantGender;
    private String participantCity;

    private Long eventId;
    private String eventTitle;
    private LocalDateTime eventStartsAt;
}
