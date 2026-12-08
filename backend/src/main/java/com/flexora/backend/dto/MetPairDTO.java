package com.flexora.backend.dto;

/**
 * Two people on the same guest list who have already attended an event
 * together, and how many times.
 */
public record MetPairDTO(Long firstParticipantId,
                         String firstParticipantName,
                         Long secondParticipantId,
                         String secondParticipantName,
                         long sharedEvents) {
}
