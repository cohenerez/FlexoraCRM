package com.flexora.backend.integration.sms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What counts as a number we can text.
 *
 * Everything the matchmaker types by hand goes through here, so the shapes
 * below are the ones that actually turn up in her lists: a local 05x number,
 * the same number pasted from WhatsApp with a +972, and the occasional
 * landline or half-typed number that has to be refused rather than guessed at.
 */
class IsraeliPhoneTest {

    @Nested
    @DisplayName("numbers we accept")
    class Accepted {

        @ParameterizedTest(name = "[{index}] {0} -> {1}")
        @CsvSource({
                // already in the shape we store
                "0501234567,         0501234567",
                "0541234567,         0541234567",
                // punctuation and spacing the matchmaker types
                "050-123-4567,       0501234567",
                "050 123 4567,       0501234567",
                "'  052-9876543  ',  0529876543",
                "(053) 111-2222,     0531112222",
                // international, in the three forms that get pasted
                "+972501234567,      0501234567",
                "972501234567,       0501234567",
                "00972501234567,     0501234567",
                "+972-50-123-4567,   0501234567",
                // mobile typed without its leading zero
                "501234567,          0501234567"
        })
        void normalizeTo(String typed, String stored) {
            assertThat(IsraeliPhone.normalize(typed)).isEqualTo(stored);
        }

        @Test
        @DisplayName("a usable number is sendable")
        void sendable() {
            assertThat(IsraeliPhone.isSendable("+972 50-123-4567")).isTrue();
        }
    }

    @Nested
    @DisplayName("numbers we refuse rather than guess at")
    class Refused {

        @ParameterizedTest(name = "[{index}] {0}")
        @ValueSource(strings = {
                "",
                "   ",
                "not a phone",
                "050123456",        // one digit short of a mobile
                "05012345678",      // one digit too many
                "+97250123456",     // eight national digits
                "+9725012345678",   // ten national digits
                "03-1234567",       // a nine-digit landline: fine to call, not to text
                "1-800-123-456",    // service number
                "+14155550123"      // not an Israeli number at all
        })
        void normalizeToNull(String typed) {
            assertThat(IsraeliPhone.normalize(typed)).isNull();
        }

        @Test
        @DisplayName("null in, null out")
        void nullStaysNull() {
            assertThat(IsraeliPhone.normalize(null)).isNull();
            assertThat(IsraeliPhone.isSendable(null)).isFalse();
        }

        @Test
        @DisplayName("a refused number is not sendable")
        void notSendable() {
            assertThat(IsraeliPhone.isSendable("03-1234567")).isFalse();
        }
    }

    @Test
    @DisplayName("a country code in front of a leading zero is not caught")
    void countryCodeAndLeadingZeroTogether() {
        // "+972" followed by a national number that still has its 0 leaves nine
        // digits, which is the length a real national number has, so it is
        // accepted and a second zero is prepended. The result is not a number
        // anyone can be reached on. Worth tightening if these start appearing
        // in the lists; pinned here so the change is a deliberate one.
        assertThat(IsraeliPhone.normalize("+972050123456")).isEqualTo("0050123456");
    }

    @Test
    @DisplayName("normalising twice changes nothing")
    void idempotent() {
        String once = IsraeliPhone.normalize("+972-50-123-4567");
        assertThat(IsraeliPhone.normalize(once)).isEqualTo(once);
    }
}
