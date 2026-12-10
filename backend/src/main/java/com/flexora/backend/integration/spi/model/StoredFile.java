package com.flexora.backend.integration.spi.model;

import java.time.Instant;

/** A file in whatever store is behind {@link com.flexora.backend.integration.spi.FileGateway}. */
public record StoredFile(String id,
                         String name,
                         String mimeType,
                         Long sizeBytes,
                         String viewUrl,
                         Instant modifiedAt) {
}
