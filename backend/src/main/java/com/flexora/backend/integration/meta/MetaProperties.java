package com.flexora.backend.integration.meta;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;


@ConfigurationProperties("meta")
public record MetaProperties(
        @DefaultValue("https://graph.facebook.com") String graphUrl,
        @DefaultValue("v21.0") String apiVersion,
        @DefaultValue("") String appSecret,
        @DefaultValue("") String verifyToken,
        @DefaultValue("") String pageToken,
        @DefaultValue("10s") Duration timeout) {

    public boolean canVerify() {
        return !appSecret.isBlank();
    }

    public boolean canRetrieve() {
        return !pageToken.isBlank();
    }
}
