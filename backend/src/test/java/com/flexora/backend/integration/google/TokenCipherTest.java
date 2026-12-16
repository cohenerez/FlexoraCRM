package com.flexora.backend.integration.google;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Google refresh tokens at rest.
 *
 * A refresh token is a standing key to the matchmaker's mailbox and Drive, so
 * what matters here is that it comes back exactly as it went in, that the
 * stored form reveals nothing, and that a changed key fails loudly instead of
 * returning something plausible.
 */
class TokenCipherTest {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String OTHER_KEY = Base64.getEncoder().encodeToString(filled((byte) 7));

    private static byte[] filled(byte value) {
        byte[] bytes = new byte[32];
        java.util.Arrays.fill(bytes, value);
        return bytes;
    }

    @Test
    @DisplayName("a token comes back exactly as it went in")
    void roundTrip() {
        TokenCipher cipher = new TokenCipher(KEY);
        String token = "1//0gS-long-looking-refresh-token_with.punctuation";
        assertThat(cipher.decrypt(cipher.encrypt(token))).isEqualTo(token);
    }

    @Test
    @DisplayName("Hebrew and emoji survive the round trip")
    void roundTripNonAscii() {
        TokenCipher cipher = new TokenCipher(KEY);
        String text = "אפרת — שדכנית 💍";
        assertThat(cipher.decrypt(cipher.encrypt(text))).isEqualTo(text);
    }

    @Test
    @DisplayName("an empty token is still a value, not a gap")
    void roundTripEmptyString() {
        TokenCipher cipher = new TokenCipher(KEY);
        assertThat(cipher.decrypt(cipher.encrypt(""))).isEmpty();
    }

    @Test
    @DisplayName("null passes straight through, both ways")
    void nullPassesThrough() {
        TokenCipher cipher = new TokenCipher(KEY);
        assertThat(cipher.encrypt(null)).isNull();
        assertThat(cipher.decrypt(null)).isNull();
    }

    @Test
    @DisplayName("the stored form does not contain the token")
    void storedFormHidesTheToken() {
        TokenCipher cipher = new TokenCipher(KEY);
        String token = "a-refresh-token";
        assertThat(cipher.encrypt(token)).doesNotContain(token);
    }

    @Test
    @DisplayName("the same token encrypts differently every time")
    void freshIvEveryTime() {
        TokenCipher cipher = new TokenCipher(KEY);
        assertThat(cipher.encrypt("same-token")).isNotEqualTo(cipher.encrypt("same-token"));
    }

    @Test
    @DisplayName("a token encrypted under one key cannot be read under another")
    void refusesAnotherKey() {
        String stored = new TokenCipher(KEY).encrypt("a-refresh-token");
        assertThatThrownBy(() -> new TokenCipher(OTHER_KEY).decrypt(stored))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_TOKEN_KEY");
    }

    @Test
    @DisplayName("tampered ciphertext is refused, not decoded")
    void refusesTamperedCiphertext() {
        TokenCipher cipher = new TokenCipher(KEY);
        byte[] bytes = Base64.getDecoder().decode(cipher.encrypt("a-refresh-token"));
        bytes[bytes.length - 1] ^= 0x01;
        String tampered = Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> cipher.decrypt(tampered)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("something that is not ciphertext at all is refused")
    void refusesGarbage() {
        TokenCipher cipher = new TokenCipher(KEY);
        assertThatThrownBy(() -> cipher.decrypt("not base64 at all"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipher.decrypt(Base64.getEncoder().encodeToString(new byte[4])))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("a key of the wrong size is rejected at startup, not at first use")
    void rejectsWrongSizedKey() {
        String tooShort = Base64.getEncoder().encodeToString(new byte[16]);
        assertThatThrownBy(() -> new TokenCipher(tooShort))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    @DisplayName("with no key configured it still works, for this run only")
    void generatesEphemeralKey() {
        TokenCipher first = new TokenCipher("");
        assertThat(first.decrypt(first.encrypt("a-refresh-token"))).isEqualTo("a-refresh-token");

        // Each instance invents its own key, which is exactly why a token
        // stored without APP_TOKEN_KEY set does not survive a restart.
        String stored = first.encrypt("a-refresh-token");
        assertThatThrownBy(() -> new TokenCipher(null).decrypt(stored))
                .isInstanceOf(IllegalStateException.class);
    }
}
