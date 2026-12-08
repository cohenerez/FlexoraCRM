package com.flexora.backend.repository.spec;

import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.flexora.backend.model.Gender;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantStatus;


public final class ParticipantSpecifications {

    private ParticipantSpecifications() {
    }

    public static Specification<Participant> hasStatus(ParticipantStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<Participant> hasGender(Gender gender) {
        return (root, query, cb) -> gender == null ? null : cb.equal(root.get("gender"), gender);
    }

    public static Specification<Participant> cityContains(String city) {
        return (root, query, cb) -> (city == null || city.isBlank())
                ? null
                : cb.like(cb.lower(root.get("city")), "%" + city.toLowerCase() + "%");
    }

    /** age >= min, i.e. born on or before today minus min years. */
    public static Specification<Participant> ageAtLeast(Integer min) {
        return (root, query, cb) -> min == null
                ? null
                : cb.lessThanOrEqualTo(root.get("birthDate"), LocalDate.now().minusYears(min));
    }

    /** age <= max, i.e. born after today minus (max + 1) years. */
    public static Specification<Participant> ageAtMost(Integer max) {
        return (root, query, cb) -> max == null
                ? null
                : cb.greaterThan(root.get("birthDate"), LocalDate.now().minusYears(max + 1L));
    }

    /** Matches first name, last name or phone. */
    public static Specification<Participant> textSearch(String text) {
        return (root, query, cb) -> {
            if (text == null || text.isBlank()) {
                return null;
            }
            String like = "%" + text.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("firstName")), like),
                    cb.like(cb.lower(root.get("lastName")), like),
                    cb.like(cb.lower(root.get("phone")), like));
        };
    }

    /** Statuses that must never appear, whatever else was asked for. */
    public static Specification<Participant> statusNotIn(java.util.Collection<ParticipantStatus> statuses) {
        return (root, query, cb) -> (statuses == null || statuses.isEmpty())
                ? null
                : cb.not(root.get("status").in(statuses));
    }

    public static Specification<Participant> excludeIds(java.util.Collection<Long> ids) {
        return (root, query, cb) -> (ids == null || ids.isEmpty())
                ? null
                : cb.not(root.get("id").in(ids));
    }
}
