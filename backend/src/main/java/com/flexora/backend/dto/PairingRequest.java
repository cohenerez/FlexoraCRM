package com.flexora.backend.dto;

import java.time.LocalDate;

import com.flexora.backend.model.PairingOrigin;
import com.flexora.backend.model.PairingStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Create and update share a shape. Every field is optional on update; only the
 * two participant ids are required on create, and they are ignored on update
 * because moving a pairing to different people is not an edit, it is a
 * different pairing.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PairingRequest {

    private Long participantAId;
    private Long participantBId;
    private PairingStatus status;
    private PairingOrigin origin;
    private Long sourceEventId;
    private LocalDate metOn;
    private String notes;
}
