package com.flexora.backend.integration.spi.model;

import java.util.List;

public record OutgoingMail(List<String> to, String subject, String body) {
}
