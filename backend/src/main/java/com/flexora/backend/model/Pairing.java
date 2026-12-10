package com.flexora.backend.model;

import java.time.LocalDate;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(
    name = "pairings",
    indexes = {
        @Index(name = "idx_pairing_participant_a", columnList = "participant_a_id"),
        @Index(name = "idx_pairing_participant_b", columnList = "participant_b_id"),
        @Index(name = "idx_pairing_status", columnList = "status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pairing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_a_id", nullable = false)
    private Participant participantA;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_b_id", nullable = false)
    private Participant participantB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PairingStatus status = PairingStatus.SUGGESTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PairingOrigin origin = PairingOrigin.MATCHMAKER;

    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_event_id")
    private Event sourceEvent;

   
    @Column(name = "details_shared_at")
    private LocalDateTime detailsSharedAt;

    /** The date they met, when it is known. */
    @Column(name = "met_on")
    private LocalDate metOn;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

   
    public boolean hasMet() {
        return status == PairingStatus.MET
                || status == PairingStatus.CONTINUING
                || metOn != null;
    }

    /** Anything that is not finished. */
    public boolean isOpen() {
        return status != PairingStatus.CLOSED;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
