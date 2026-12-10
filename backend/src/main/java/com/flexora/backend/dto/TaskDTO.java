package com.flexora.backend.dto;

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
    private LocalDateTime dueAt;
    private TaskStatus status;
    private TaskPriority priority;

    private Long participantId;
    private String participantName;

    private Long eventId;
    private String eventTitle;

    private Long assigneeId;
    private String assigneeName;

    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
