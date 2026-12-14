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
import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.service.IntakeService;

/**
 * Where Meta delivers new leads.
 *
 * Two things about this endpoint are unlike every other one in the app. It
 * cannot require a login, because the caller is Meta's server and has no
 * session; its signature is what authenticates it instead. And it answers 200
 * to almost everything, because Meta retries what it believes failed and will
 * eventually stop delivering to an endpoint that keeps erroring - so a lead we
 * cannot process is recorded and acknowledged rather than rejected.
 */
@RestController
@RequestMapping("/api/webhooks/meta")
public class MetaWebhookController {

    private static final Logger log = LoggerFactory.getLogger(MetaWebhookController.class);

    private final MetaProperties properties;
    private final MetaLeadClient leads;
    private final IntakeService intake;
    private final ObjectMapper json = new ObjectMapper();

    public MetaWebhookController(MetaProperties properties, MetaLeadClient leads, IntakeService intake) {
        this.properties = properties;
        this.leads = leads;
        this.intake = intake;
    }

    /**
     * The handshake. Meta calls this once when the webhook is registered and
     * expects hub.challenge echoed back as plain text, nothing around it.
     */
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

    /**
     * The raw body is taken as a String rather than a parsed object because the
     * signature covers the exact bytes Meta sent. Re-serialising a parsed tree
     * changes whitespace and key order, and the signature stops matching.
     */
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
                handle(leadgenId);
            }
        }
        return ResponseEntity.ok().build();
    }

    private void handle(String leadgenId) {
        if (!properties.canRetrieve()) {
            log.error("Lead {} arrived but no Page token is configured, so its "
                    + "answers cannot be fetched", leadgenId);
            return;
        }
        try {
            IntakeLead lead = leads.fetch(leadgenId);
            intake.submit(lead);
            log.info("Took in Meta lead {}", leadgenId);
        } catch (MetaLeadException e) {
            // Acknowledged on purpose. Meta would retry, and a retry fails the
            // same way; the loss is visible in the log rather than silent.
            log.error("Could not read Meta lead {}: {}", leadgenId, e.getMessage());
        } catch (RuntimeException e) {
            log.error("Could not take in Meta lead {}", leadgenId, e);
        }
    }
}
