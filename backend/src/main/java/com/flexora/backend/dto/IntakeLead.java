package com.flexora.backend.dto;

import java.time.LocalDate;

import com.flexora.backend.model.Gender;
import com.flexora.backend.model.ParticipantSource;

/**
 * A lead in the shape the intake service understands, whatever sent it.
 *
 * Meta, a Google form and a pasted row all become one of these before anything
 * is decided about them, so the matching rules exist once rather than once per
 * source.
 */
public record IntakeLead(
        ParticipantSource source,
        String externalId,
        String firstName,
        String lastName,
        String phone,
        String email,
        Gender gender,
        LocalDate birthDate,
        String city,
        Boolean marketingConsent,
        String rawPayload) {
}
