package com.flexora.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.flexora.backend.model.EventStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@ToString
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventDTO {

    private Long id;
    private String title;
    private LocalDateTime startsAt;
    private String location;
    private Integer capacity;
    private Integer targetAgeMin;
    private Integer targetAgeMax;
    private BigDecimal price;
    private EventStatus status;
    private String notes;
    /** When invitations should go out by themselves; null means Efrat sends them. */
    private LocalDateTime invitesSendAt;

    /** Server-owned: when the automatic run actually happened. */
    private LocalDateTime invitesSentAt;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** Filled by the service, not mapped from the entity. */
    private Long confirmedCount;
    private Long attendedCount;
    private Long seatsLeft;
}
