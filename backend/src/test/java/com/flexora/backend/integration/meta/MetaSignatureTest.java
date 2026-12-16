package com.flexora.backend.integration.meta;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The gate on the Meta webhook.
 *
 * Anyone can post to that endpoint, so this check is the only thing standing
 * between a stranger and the intake queue. The tests below say what a valid
 * header looks like and, more importantly, that everything else is refused.
 */
class MetaSignatureTest {

    private static final String SECRET = "a-very-secret-app-secret";
    private static final String BODY = "{\"entry\":[{\"changes\":[{\"field\":\"leadgen\"}]}]}";

    /** The header Meta would send for this body and secret. */
    private static String signatureFor(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("accepts the signature Meta would send")
    void acceptsGenuineSignature() throws Exception {
        assertThat(MetaSignature.matches(signatureFor(BODY, SECRET), BODY, SECRET)).isTrue();
    }

    @Test
    @DisplayName("hex case does not matter")
    void acceptsUppercaseHex() throws Exception {
        String upper = signatureFor(BODY, SECRET).toUpperCase(Locale.ROOT).replace("SHA256=", "sha256=");
        assertThat(MetaSignature.matches(upper, BODY, SECRET)).isTrue();
    }

    @Test
    @DisplayName("surrounding whitespace is tolerated")
    void toleratesWhitespace() throws Exception {
        String padded = "sha256= " + signatureFor(BODY, SECRET).substring("sha256=".length()) + "  ";
        assertThat(MetaSignature.matches(padded, BODY, SECRET)).isTrue();
    }

    @Test
    @DisplayName("refuses a body that has been altered in transit")
    void refusesAlteredBody() throws Exception {
        String header = signatureFor(BODY, SECRET);
        assertThat(MetaSignature.matches(header, BODY + " ", SECRET)).isFalse();
        assertThat(MetaSignature.matches(header, "{}", SECRET)).isFalse();
    }

    @Test
    @DisplayName("refuses a signature made with another secret")
    void refusesWrongSecret() throws Exception {
        assertThat(MetaSignature.matches(signatureFor(BODY, "someone-elses-secret"), BODY, SECRET)).isFalse();
    }

    @Test
    @DisplayName("refuses a missing or malformed header")
    void refusesMalformedHeader() {
        assertThat(MetaSignature.matches(null, BODY, SECRET)).isFalse();
        assertThat(MetaSignature.matches("", BODY, SECRET)).isFalse();
        assertThat(MetaSignature.matches("deadbeef", BODY, SECRET)).isFalse();
        assertThat(MetaSignature.matches("sha1=deadbeef", BODY, SECRET)).isFalse();
        assertThat(MetaSignature.matches("sha256=", BODY, SECRET)).isFalse();
        assertThat(MetaSignature.matches("sha256=not-hex-at-all", BODY, SECRET)).isFalse();
        assertThat(MetaSignature.matches("sha256=abc", BODY, SECRET)).isFalse();
    }

    @Test
    @DisplayName("refuses everything when no secret is configured")
    void refusesWithoutSecret() throws Exception {
        String header = signatureFor(BODY, SECRET);
        assertThat(MetaSignature.matches(header, BODY, null)).isFalse();
        assertThat(MetaSignature.matches(header, BODY, "")).isFalse();
        assertThat(MetaSignature.matches(header, BODY, "   ")).isFalse();
    }

    @Test
    @DisplayName("an empty body still has a signature of its own")
    void handlesEmptyBody() throws Exception {
        assertThat(MetaSignature.matches(signatureFor("", SECRET), "", SECRET)).isTrue();
        assertThat(MetaSignature.matches(signatureFor("", SECRET), BODY, SECRET)).isFalse();
    }
}
