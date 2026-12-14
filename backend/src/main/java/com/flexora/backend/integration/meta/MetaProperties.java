package com.flexora.backend.integration.meta;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * What the Meta adapter needs. Nothing here has a usable default on purpose:
 * an unconfigured adapter must refuse, not half-work.
 */
@ConfigurationProperties("meta")
public record MetaProperties(
        @DefaultValue("https://graph.facebook.com") String graphUrl,
        @DefaultValue("v21.0") String apiVersion,
        /** App secret, used to verify the signature on every webhook. */
        @DefaultValue("") String appSecret,
        /** The string Meta echoes back during webhook setup. */
        @DefaultValue("") String verifyToken,
        /** Long-lived Page token. A user token is rejected by the leads endpoint. */
        @DefaultValue("") String pageToken,
        @DefaultValue("10s") Duration timeout) {

    public boolean canVerify() {
        return !appSecret.isBlank();
    }

    public boolean canRetrieve() {
        return !pageToken.isBlank();
    }
}
