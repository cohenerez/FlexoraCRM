package com.flexora.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MatchPreferences {

    @Enumerated(EnumType.STRING)
    @Column(name = "pref_gender", length = 20)
    private Gender preferredGender;

    @Column(name = "pref_age_min")
    private Integer ageMin;

    @Column(name = "pref_age_max")
    private Integer ageMax;

    /** Free text for now: "מרכז, שפלה". Becomes a real list if filtering needs it. */
    @Column(name = "pref_areas", length = 255)
    private String areas;
}
