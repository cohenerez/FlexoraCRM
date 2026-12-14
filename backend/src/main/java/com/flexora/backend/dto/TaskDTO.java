package com.flexora.backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.flexora.backend.model.TaskPriority;
import com.flexora.backend.model.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskDTO {

    private Long id;
    private String title;
    private String notes;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDate dueOn;
    private boolean overdue;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;

    private Long participantId;
    private String participantName;

    private Long eventId;
    private String eventTitle;

    private Long pairingId;
    private String pairingLabel;
}
