package com.flexora.backend.integration.meta;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The X-Hub-Signature-256 header on every Meta webhook.
 *
 * This is the only thing standing between the endpoint and anyone on the
 * internet who knows the URL, because the endpoint cannot require a login -
 * Meta's servers have no session. The comparison is constant time: a plain
 * equals leaks, one byte at a time, how much of a guess was right.
 */
public final class MetaSignature {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PREFIX = "sha256=";

    private MetaSignature() {
    }

    public static boolean matches(String header, String rawBody, String appSecret) {
        if (header == null || !header.startsWith(PREFIX) || appSecret == null || appSecret.isBlank()) {
            return false;
        }
        byte[] expected = hmac(rawBody, appSecret);
        byte[] given;
        try {
            given = HexFormat.of().parseHex(header.substring(PREFIX.length()).trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(expected, given);
    }

    private static byte[] hmac(String body, String secret) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Could not compute the webhook signature", e);
        }
    }
}
