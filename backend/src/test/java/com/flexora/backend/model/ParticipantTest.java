package com.flexora.backend.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ParticipantTest {

    private static Participant born(LocalDate date) {
        Participant p = new Participant();
        p.setBirthDate(date);
        return p;
    }

    @Test
    @DisplayName("age is counted in completed years")
    void ageInCompletedYears() {
        LocalDate today = LocalDate.now();
        assertThat(born(today.minusYears(30)).getAge()).isEqualTo(30);
        assertThat(born(today.minusYears(30).plusDays(1)).getAge()).isEqualTo(29);
    }

    @Test
    @DisplayName("a birthday today counts")
    void birthdayToday() {
        assertThat(born(LocalDate.now().minusYears(41)).getAge()).isEqualTo(41);
    }

    @Test
    @DisplayName("no birth date means no age, not zero")
    void noBirthDateNoAge() {
        assertThat(born(null).getAge()).isNull();
    }

    @Test
    @DisplayName("the full name joins what is there")
    void fullName() {
        Participant p = new Participant();
        p.setFirstName("אפרת");
        p.setLastName("לוי");
        assertThat(p.getFullName()).isEqualTo("אפרת לוי");
    }

    @Test
    @DisplayName("a missing surname leaves no trailing space")
    void fullNameWithoutSurname() {
        Participant p = new Participant();
        p.setFirstName("אפרת");

        assertThat(p.getFullName()).isEqualTo("אפרת");
        p.setLastName("   ");
        assertThat(p.getFullName()).isEqualTo("אפרת");
        p.setLastName("");
        assertThat(p.getFullName()).isEqualTo("אפרת");
    }

    @Test
    @DisplayName("a new participant starts as a lead who has not consented")
    void defaults() {
        Participant p = new Participant();
        assertThat(p.getStatus()).isEqualTo(ParticipantStatus.LEAD);
        assertThat(p.getSource()).isEqualTo(ParticipantSource.MANUAL);
        assertThat(p.isMarketingConsent()).isFalse();
        assertThat(p.getPreferences()).isNotNull();
    }
}
