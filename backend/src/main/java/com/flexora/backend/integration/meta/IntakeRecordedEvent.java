package com.flexora.backend.integration.meta;

/** A lead has been written down and its transaction has committed. */
public record IntakeRecordedEvent(Long submissionId) {
}
