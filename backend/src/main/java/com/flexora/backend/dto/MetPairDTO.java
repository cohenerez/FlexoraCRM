package com.flexora.backend.dto;

/**
 * Two people on the same guest list who have already met.
 *
 * sharedEvents counts the evenings they both attended, and is zero when the
 * only thing between them is a pairing - viaPairing says whether that is the
 * case, so the warning can say how they know each other rather than only that
 * they do.
 */
public record MetPairDTO(Long firstParticipantId,
                         String firstParticipantName,
                         Long secondParticipantId,
                         String secondParticipantName,
                         long sharedEvents,
                         boolean viaPairing) {
}
