package com.flexora.backend.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One lead, exactly as it arrived.
 *
 * Every submission is kept, not only the ones that need a decision. Three
 * reasons: it answers "did the form reach us at all", it records where each
 * participant came from, and the raw payload is the evidence that someone
 * ticked the marketing box - which is what makes the SMS we send them later
 * lawful rather than merely intended.
 */
@Entity
@Table(
    name = "intake_submissions",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_intake_source_external",
        columnNames = {"source", "external_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IntakeSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipantSource source;

    /**
     * The sender's own id for this submission - Meta's leadgen_id, a form
     * response id. Unique per source, which is what makes a redelivered
     * webhook a no-op instead of a duplicate person.
     */
    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    /** As typed, for when the normalised form turns out to be wrong. */
    @Column(name = "phone_raw", length = 50)
    private String phoneRaw;

    /** National form, or null when it could not be read as an Israeli number. */
    @Column(length = 30)
    private String phone;

    @Column(length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Gender gender;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(length = 100)
    private String city;

    @Column(name = "marketing_consent", nullable = false)
    private boolean marketingConsent = false;

    /** What the source actually sent, kept verbatim. */
    @Column(name = "raw_payload", columnDefinition = "text")
    private String rawPayload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IntakeStatus status = IntakeStatus.NEEDS_REVIEW;

    /** Why it needs a decision, in Hebrew, for the review screen. */
    @Column(length = 300)
    private String reason;

    /** Set once it has become, or been applied to, a participant. */
    @Column(name = "participant_id")
    private Long participantId;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    void onCreate() {
        if (receivedAt == null) {
            receivedAt = LocalDateTime.now();
        }
    }
}
