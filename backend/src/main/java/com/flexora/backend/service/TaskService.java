package com.flexora.backend.service;

import java.util.List;
import java.util.Map;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.dto.TaskRequest;
import com.flexora.backend.model.TaskStatus;

public interface TaskService {

    List<TaskDTO> find(TaskStatus status);

    List<TaskDTO> findByParticipant(Long participantId);

    List<TaskDTO> findByEvent(Long eventId);

    List<TaskDTO> findByPairing(Long pairingId);

    TaskDTO create(TaskRequest request);

    TaskDTO update(Long id, TaskRequest request);

    TaskDTO toggle(Long id);

    boolean delete(Long id);

    Map<String, Long> summary();
}
