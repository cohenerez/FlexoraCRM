package com.flexora.backend.integration.spi.model;

import java.time.Instant;

public record StoredFile(String id,
                         String name,
                         String mimeType,
                         Long sizeBytes,
                         String viewUrl,
                         Instant modifiedAt) {
}
