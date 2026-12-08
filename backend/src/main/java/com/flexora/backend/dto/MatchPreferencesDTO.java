package com.flexora.backend.dto;

import com.flexora.backend.model.Gender;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MatchPreferencesDTO {
    private Gender preferredGender;
    private Integer ageMin;
    private Integer ageMax;
    private String areas;
}
