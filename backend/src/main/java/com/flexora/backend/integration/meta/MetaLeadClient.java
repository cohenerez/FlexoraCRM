package com.flexora.backend.integration.meta;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.ParticipantSource;

/**
 * Fetches the answers behind a leadgen_id.
 *
 * The webhook carries identifiers only - no name, no phone - so the lead is
 * read back from the Graph API in a second call. That call must use a Page
 * token; a user token with the same permission is refused with "(#190) This
 * method must be called with a Page Access Token", which is a confusing way
 * to say the token is the wrong kind rather than the wrong scope.
 */
@Component
public class MetaLeadClient {

    private static final Logger log = LoggerFactory.getLogger(MetaLeadClient.class);

    private final MetaProperties properties;
    private final RestClient client;

    public MetaLeadClient(MetaProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.timeout());
        factory.setReadTimeout(properties.timeout());
        this.client = builder.requestFactory(factory).baseUrl(properties.graphUrl()).build();
    }

    public IntakeLead fetch(String leadgenId) {
        JsonNode body;
        try {
            body = client.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/{version}/{leadId}")
                            .queryParam("fields", "created_time,field_data")
                            .queryParam("access_token", properties.pageToken())
                            .build(properties.apiVersion(), leadgenId))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            throw new MetaLeadException("Graph answered HTTP " + e.getStatusCode().value()
                    + " for lead " + leadgenId + ": " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new MetaLeadException("Graph call failed for lead " + leadgenId
                    + ": " + e.getMessage(), e);
        }
        if (body == null) {
            throw new MetaLeadException("Graph returned an empty body for lead " + leadgenId);
        }
        return toLead(leadgenId, body);
    }

    IntakeLead toLead(String leadgenId, JsonNode body) {
        Map<String, String> answers = new LinkedHashMap<>();
        for (JsonNode field : body.path("field_data")) {
            String name = field.path("name").asText("").toLowerCase();
            JsonNode values = field.path("values");
            if (!name.isEmpty() && values.isArray() && !values.isEmpty()) {
                answers.put(name, values.get(0).asText(""));
            }
        }

        String first = answers.get("first_name");
        String last = answers.get("last_name");
        if (first == null) {
            // Meta's default form asks for one full name, not two fields.
            String full = answers.getOrDefault("full_name", answers.get("name"));
            if (full != null && !full.isBlank()) {
                String[] parts = full.trim().split("\\s+", 2);
                first = parts[0];
                if (last == null && parts.length > 1) {
                    last = parts[1];
                }
            }
        }

        return new IntakeLead(
                ParticipantSource.META_LEAD_ADS,
                leadgenId,
                first,
                last,
                answers.getOrDefault("phone_number", answers.get("phone")),
                answers.get("email"),
                gender(answers.get("gender")),
                birthDate(answers.get("date_of_birth")),
                answers.getOrDefault("city", answers.get("city_name")),
                // A lead form does not carry a marketing opt-in unless Efrat
                // adds the question herself, so consent is never assumed here.
                consent(answers),
                body.toString());
    }

    private static Boolean consent(Map<String, String> answers) {
        String value = answers.get("marketing_consent");
        if (value == null) {
            return null;
        }
        String v = value.trim().toLowerCase();
        return v.equals("true") || v.equals("yes") || v.equals("1") || v.equals("כן");
    }

    private static Gender gender(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim().toLowerCase();
        if (v.startsWith("male") || v.equals("m") || v.equals("זכר") || v.equals("גבר")) {
            return Gender.MALE;
        }
        if (v.startsWith("female") || v.equals("f") || v.equals("נקבה") || v.equals("אישה")) {
            return Gender.FEMALE;
        }
        log.debug("Unrecognised gender answer from Meta: {}", value);
        return null;
    }

    private static LocalDate birthDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
