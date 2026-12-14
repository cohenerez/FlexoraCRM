package com.flexora.backend.integration.forms;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.service.IntakeService;

/**
 * Where a Google form drops its answers.
 *
 * Reading a responses sheet through Google's API would mean asking Efrat for
 * the spreadsheets scope, which is a sensitive one and drags the whole project
 * into Google's verification queue. A twenty-line Apps Script on her own form
 * posting here needs no scope at all, and she owns it.
 *
 * The secret is a plain shared string rather than an HMAC because the script
 * sends it over TLS and holds it in Efrat's own Apps Script properties; it is
 * compared in constant time all the same.
 */
@RestController
@RequestMapping("/api/webhooks/form")
public class FormWebhookController {

    private static final Logger log = LoggerFactory.getLogger(FormWebhookController.class);

    private final FormProperties properties;
    private final IntakeService intake;
    private final ObjectMapper json = new ObjectMapper();

    public FormWebhookController(FormProperties properties, IntakeService intake) {
        this.properties = properties;
        this.intake = intake;
    }

    @PostMapping
    public ResponseEntity<Void> receive(@RequestHeader(value = "X-Intake-Secret", required = false) String secret,
                                        @RequestBody String rawBody) {
        if (!properties.configured()) {
            log.error("A form submission arrived but intake.form.secret is not set; ignoring it");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (secret == null || !MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8),
                properties.secret().getBytes(StandardCharsets.UTF_8))) {
            log.warn("Rejected a form submission with a bad secret");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        JsonNode body;
        try {
            body = json.readTree(rawBody);
        } catch (Exception e) {
            log.warn("Form submission was not JSON: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }

        intake.submit(new IntakeLead(
                ParticipantSource.GOOGLE_FORM,
                text(body, "responseId"),
                text(body, "firstName"),
                text(body, "lastName"),
                text(body, "phone"),
                text(body, "email"),
                gender(text(body, "gender")),
                date(text(body, "birthDate")),
                text(body, "city"),
                body.has("marketingConsent") ? body.path("marketingConsent").asBoolean() : null,
                rawBody));

        return ResponseEntity.ok().build();
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asText(null);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Gender gender(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim().toLowerCase();
        if (v.equals("זכר") || v.equals("גבר") || v.startsWith("male") || v.equals("m")) {
            return Gender.MALE;
        }
        if (v.equals("נקבה") || v.equals("אישה") || v.startsWith("female") || v.equals("f")) {
            return Gender.FEMALE;
        }
        return null;
    }

    private static LocalDate date(String value) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
