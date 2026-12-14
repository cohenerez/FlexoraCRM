package com.flexora.backend.integration.sms;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("pulseem")
public record PulseemProperties(
        @DefaultValue("https://api.pulseem.com") String baseUrl,
        @DefaultValue("") String apiKey,
        /** The sender shown on the handset: a number, or an approved alphanumeric name. */
        @DefaultValue("") String fromNumber,
        @DefaultValue("true") boolean unsubscribeLink,
        @DefaultValue("10s") Duration timeout) {
}
