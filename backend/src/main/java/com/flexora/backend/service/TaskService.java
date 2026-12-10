package com.flexora.backend.service;

import java.util.List;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.model.TaskStatus;

public interface TaskService {

    /** Every argument is optional; null means "do not filter on this". */
    List<TaskDTO> search(TaskStatus status, Long participantId, Long eventId, Boolean overdueOnly);

    TaskDTO create(TaskDTO dto);

    TaskDTO update(Long id, TaskDTO dto);

    boolean delete(Long id);
}
