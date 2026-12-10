package com.flexora.backend.integration.spi.model;

import java.time.Instant;

/** One row in a mailbox listing. Carries no provider-specific field. */
public record MailSummary(String id,
                          String threadId,
                          String from,
                          String subject,
                          String snippet,
                          Instant receivedAt,
                          boolean unread) {
}
