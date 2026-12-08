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
    private Integer participantAge;
    private Gender participantGender;
    private String participantCity;

    private Long eventId;
    private String eventTitle;
    private LocalDateTime eventStartsAt;
}
