package com.flexora.backend.integration.meta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.service.IntakeService;


@RestController
@RequestMapping("/api/webhooks/meta")
public class MetaWebhookController {

    private static final Logger log = LoggerFactory.getLogger(MetaWebhookController.class);

    private final MetaProperties properties;
    private final IntakeService intake;
    private final ObjectMapper json = new ObjectMapper();

    public MetaWebhookController(MetaProperties properties, IntakeService intake) {
        this.properties = properties;
        this.intake = intake;
    }


    @GetMapping
    public ResponseEntity<String> verify(@RequestParam("hub.mode") String mode,
                                         @RequestParam("hub.verify_token") String token,
                                         @RequestParam("hub.challenge") String challenge) {
        if (!"subscribe".equals(mode) || properties.verifyToken().isBlank()
                || !properties.verifyToken().equals(token)) {
            log.warn("Rejected a Meta webhook verification with the wrong token");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(challenge);
    }


    @PostMapping
    public ResponseEntity<Void> receive(
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody String rawBody) {

        if (!properties.canVerify()) {
            log.error("A Meta webhook arrived but no app secret is configured; ignoring it");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (!MetaSignature.matches(signature, rawBody, properties.appSecret())) {
            log.warn("Rejected a Meta webhook with a bad signature");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        JsonNode body;
        try {
            body = json.readTree(rawBody);
        } catch (Exception e) {
            log.warn("Meta webhook body was not JSON: {}", e.getMessage());
            return ResponseEntity.ok().build();
        }

        if (!"page".equals(body.path("object").asText())) {
            return ResponseEntity.ok().build();
        }

        for (JsonNode entry : body.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                if (!"leadgen".equals(change.path("field").asText())) {
                    continue;
                }
                String leadgenId = change.path("value").path("leadgen_id").asText(null);
                if (leadgenId == null || leadgenId.isBlank()) {
                    continue;
                }
                handle(leadgenId, rawBody);
            }
        }
        return ResponseEntity.ok().build();
    }


    private void handle(String leadgenId, String rawBody) {
        try {
            if (intake.record(ParticipantSource.META_LEAD_ADS, leadgenId, rawBody)) {
                log.info("Recorded Meta lead {}", leadgenId);
            } else {
                log.debug("Meta lead {} was already recorded", leadgenId);
            }
        } catch (RuntimeException e) {

            log.error("Could not record Meta lead {}", leadgenId, e);
            throw e;
        }
    }
}
