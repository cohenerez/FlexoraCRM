package com.flexora.backend.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PairingTest {

    private static Pairing with(PairingStatus status, LocalDate metOn) {
        Pairing pairing = new Pairing();
        pairing.setStatus(status);
        pairing.setMetOn(metOn);
        return pairing;
    }

    @ParameterizedTest(name = "{0} counts as met")
    @EnumSource(value = PairingStatus.class, names = {"MET", "CONTINUING"})
    void statusMeansMet(PairingStatus status) {
        assertThat(with(status, null).hasMet()).isTrue();
    }

    @ParameterizedTest(name = "{0} on its own does not count as met")
    @EnumSource(value = PairingStatus.class, names = {"SUGGESTED", "DETAILS_SHARED", "CLOSED"})
    void statusDoesNotMeanMet(PairingStatus status) {
        assertThat(with(status, null).hasMet()).isFalse();
    }

    @ParameterizedTest(name = "a date on a {0} pairing means they met")
    @EnumSource(PairingStatus.class)
    void aDateAlwaysMeansMet(PairingStatus status) {
        // A date is a fact and a status is a label, so a recorded meeting
        // counts even on a pairing that was later closed.
        assertThat(with(status, LocalDate.now().minusWeeks(2)).hasMet()).isTrue();
    }

    @Test
    @DisplayName("open means anything other than closed")
    void openUntilClosed() {
        assertThat(with(PairingStatus.SUGGESTED, null).isOpen()).isTrue();
        assertThat(with(PairingStatus.MET, null).isOpen()).isTrue();
        assertThat(with(PairingStatus.CLOSED, null).isOpen()).isFalse();
    }

    @Test
    @DisplayName("a new pairing is a suggestion from the matchmaker")
    void defaults() {
        Pairing pairing = new Pairing();
        assertThat(pairing.getStatus()).isEqualTo(PairingStatus.SUGGESTED);
        assertThat(pairing.getOrigin()).isEqualTo(PairingOrigin.MATCHMAKER);
        assertThat(pairing.hasMet()).isFalse();
    }
}
