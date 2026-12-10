package com.flexora.backend.integration.spi.model;

import java.time.Instant;
import java.util.List;

public record MailMessage(String id,
                          String threadId,
                          String from,
                          List<String> to,
                          String subject,
                          String body,
                          Instant receivedAt) {
}
