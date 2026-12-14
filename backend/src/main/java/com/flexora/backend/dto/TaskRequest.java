package com.flexora.backend.dto;

import java.time.LocalDate;

import com.flexora.backend.model.TaskPriority;
import com.flexora.backend.model.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Create and update share a shape. On update every field is optional and only
 * what arrives is applied, so a screen can send one changed field.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskRequest {

    private String title;
    private String notes;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDate dueOn;
    private Long participantId;
    private Long eventId;
    private Long pairingId;
}
