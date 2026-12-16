package com.flexora.backend.converter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StringSetConverterTest {

    private StringSetConverter converter;

    @BeforeEach
    void setUp() {
        converter = new StringSetConverter();
    }

    @Test
    @DisplayName("a set becomes one comma-separated column")
    void writesCommaSeparated() {
        Set<String> areas = new LinkedHashSet<>(Set.of());
        areas.add("מרכז");
        areas.add("שרון");
        assertThat(converter.convertToDatabaseColumn(areas)).isEqualTo("מרכז,שרון");
    }

    @Test
    @DisplayName("a single value needs no separator")
    void writesSingleValue() {
        assertThat(converter.convertToDatabaseColumn(Set.of("ירושלים"))).isEqualTo("ירושלים");
    }

    @Test
    @DisplayName("nothing to store is stored as null, not as an empty string")
    void writesNullForEmpty() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToDatabaseColumn(Set.of())).isNull();
    }

    @Test
    @DisplayName("a column becomes a set")
    void readsCommaSeparated() {
        assertThat(converter.convertToEntityAttribute("מרכז,שרון,דרום"))
                .containsExactlyInAnyOrder("מרכז", "שרון", "דרום");
    }

    @Test
    @DisplayName("an empty column reads as an empty set, never null")
    void readsEmptyAsEmptySet() {
        assertThat(converter.convertToEntityAttribute(null)).isNotNull().isEmpty();
        assertThat(converter.convertToEntityAttribute("")).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("a repeated value collapses, because it is a set")
    void collapsesDuplicates() {
        assertThat(converter.convertToEntityAttribute("מרכז,מרכז")).containsExactly("מרכז");
    }

    @Test
    @DisplayName("a value survives a round trip")
    void roundTrip() {
        Set<String> original = Set.of("מרכז", "שפלה");
        assertThat(converter.convertToEntityAttribute(converter.convertToDatabaseColumn(original)))
                .isEqualTo(original);
    }

    @Test
    @DisplayName("surrounding spaces are kept as typed")
    void keepsSpacesAsTyped() {
        // The converter splits on the comma and nothing else, so "a, b" comes
        // back with the space attached. Trimming belongs upstream, where the
        // value is typed; pinned here so a change to either side is noticed.
        assertThat(converter.convertToEntityAttribute("מרכז, שרון"))
                .containsExactlyInAnyOrder("מרכז", " שרון");
    }
}
