package com.flexora.backend.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(
    name = "invitations",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_invitation_participant_event",
        columnNames = {"participant_id", "event_id"}
    ),
    indexes = {
        @Index(name = "idx_invitation_event", columnList = "event_id"),
        @Index(name = "idx_invitation_participant", columnList = "participant_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Invitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private Participant participant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.INVITED;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private InvitationChannel channel;

    /** When the carrier accepted this guest's message. Null means it never went. */
    @Column(name = "sms_sent_at")
    private LocalDateTime smsSentAt;

    /**
     * Why it did not go, in the carrier's words. A kosher handset lands here,
     * and that is worth seeing rather than silently counting as delivered.
     */
    @Column(name = "sms_error", length = 300)
    private String smsError;

    @Column(name = "invited_at", nullable = false, updatable = false)
    private LocalDateTime invitedAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @Column(columnDefinition = "text")
    private String notes;

    @PrePersist
    protected void onCreate() {
        if (invitedAt == null) {
            invitedAt = LocalDateTime.now();
        }
    }
}
