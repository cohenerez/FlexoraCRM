package com.flexora.backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.flexora.backend.model.Gender;
import com.flexora.backend.model.PairingOrigin;
import com.flexora.backend.model.PairingStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PairingDTO {

    private Long id;
    private PairingStatus status;
    private PairingOrigin origin;
    private LocalDateTime detailsSharedAt;
    private LocalDate metOn;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Long participantAId;
    private String participantAName;
    private String participantAPhone;
    private Integer participantAAge;
    private Gender participantAGender;
    private String participantACity;

    private Long participantBId;
    private String participantBName;
    private String participantBPhone;
    private Integer participantBAge;
    private Gender participantBGender;
    private String participantBCity;

    private Long sourceEventId;
    private String sourceEventTitle;
    private LocalDateTime sourceEventStartsAt;
}
