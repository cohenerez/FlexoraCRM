package com.flexora.backend.integration.spi.model;

import java.time.Instant;

public record MailSummary(String id,
                          String threadId,
                          String from,
                          String subject,
                          String snippet,
                          Instant receivedAt,
                          boolean unread) {
}
