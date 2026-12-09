package com.flexora.backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.flexora.backend.model.Gender;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.model.ParticipantStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@ToString
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParticipantDTO {

    private Long id;
    private String firstName;
    private String lastName;
    private String phone;
    private String email;
    private Gender gender;
    private LocalDate birthDate;
    private String city;
    private ParticipantStatus status;
    private ParticipantSource source;
    private MatchPreferencesDTO preferences;
    private String notes;
    private boolean marketingConsent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** Derived from birthDate on the way out; ignored on the way in. */
    private Integer age;

    /** Convenience for tables and message templates. */
    private String fullName;

    /**
     * Only filled by the event-candidates endpoint: how many people already on
     * that event's guest list this person has met before. Null everywhere else.
     */
    private Long metGuests;
}
