package com.flexora.backend.integration.sms;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.flexora.backend.integration.spi.SmsGateway;


@Component
@ConditionalOnProperty(prefix = "sms", name = "provider", havingValue = "pulseem")
public class PulseemSmsGateway implements SmsGateway {

    static final String SEND_SMS_PATH = "/api/v1/SmsApi/SendSms";


    static final Set<String> PERMANENT_REFUSALS =
            Set.of("INVALID_PHONE_NUMBER", "BLOCKED", "KOSHER", "PALESTINIAN_AUTHORITY");

    private static final Logger log = LoggerFactory.getLogger(PulseemSmsGateway.class);

    private final PulseemProperties properties;
    private final RestClient client;

    @Autowired
    public PulseemSmsGateway(PulseemProperties properties, RestClient.Builder builder) {
        this(properties, builder
                .requestFactory(withTimeouts(properties))
                .baseUrl(properties.baseUrl())
                .defaultHeader("APIKey", properties.apiKey())
                .build());
    }

    PulseemSmsGateway(PulseemProperties properties, RestClient client) {
        this.properties = properties;
        this.client = client;
    }

    private static SimpleClientHttpRequestFactory withTimeouts(PulseemProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.timeout());
        requestFactory.setReadTimeout(properties.timeout());
        return requestFactory;
    }

    @Override
    public boolean isConfigured() {
        return StringUtils.hasText(properties.apiKey()) && StringUtils.hasText(properties.fromNumber());
    }

    @Override
    public void send(String phone, String text, String reference) {
        String number = IsraeliPhone.normalize(phone);
        if (number == null) {
            throw new SmsRejectedException("Not a number a message can be sent to: " + phone);
        }

        Map<String, Object> request = Map.of(
                "sendId", UUID.randomUUID().toString(),
                "isAsync", false,
                "smsSendData", Map.of(
                        "fromNumber", properties.fromNumber(),
                        "toNumberList", List.of(number),
                        "referenceList", List.of(reference),
                        "textList", List.of(text),
                        "isAutomaticUnsubscribeLink", properties.unsubscribeLink()));

        JsonNode response;
        try {
            response = client.post()
                    .uri(SEND_SMS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            throw new SmsDeliveryException("Pulseem answered HTTP " + e.getStatusCode().value()
                    + ": " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new SmsDeliveryException("Pulseem call failed: " + e.getMessage(), e);
        }

        checkResponse(response, reference);
        log.debug("Pulseem accepted SMS {}", reference);
    }

    private static void checkResponse(JsonNode response, String reference) {
        if (response == null) {
            throw new SmsDeliveryException("Pulseem answered with an empty body");
        }

        String result = text(response.path("items").path(0).path("message"));
        if (result != null && !"SUCCESS".equalsIgnoreCase(result)) {
            String message = "Pulseem refused SMS " + reference + ": " + result;
            if (PERMANENT_REFUSALS.contains(result.toUpperCase(Locale.ROOT))) {
                throw new SmsRejectedException(message);
            }
            throw new SmsDeliveryException(message);
        }

        String error = text(response.path("error"));
        String status = text(response.path("status"));
        if (error != null || (status != null && !"SUCCESS".equalsIgnoreCase(status))) {
            throw new SmsDeliveryException("Pulseem refused the request: "
                    + (error != null ? error : status));
        }
    }

    private static String text(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        String value = node.asText();
        return value.isBlank() ? null : value;
    }
}
