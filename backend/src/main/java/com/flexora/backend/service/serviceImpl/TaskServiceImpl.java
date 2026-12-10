package com.flexora.backend.service.serviceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.mapper.TaskMapper;
import com.flexora.backend.model.Task;
import com.flexora.backend.model.TaskPriority;
import com.flexora.backend.model.TaskStatus;
import com.flexora.backend.repository.AppUserRepository;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.repository.TaskRepository;
import com.flexora.backend.service.TaskService;

@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final ParticipantRepository participantRepository;
    private final EventRepository eventRepository;
    private final AppUserRepository appUserRepository;
    private final TaskMapper taskMapper;

    public TaskServiceImpl(TaskRepository taskRepository,
                           ParticipantRepository participantRepository,
                           EventRepository eventRepository,
                           AppUserRepository appUserRepository,
                           TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.participantRepository = participantRepository;
        this.eventRepository = eventRepository;
        this.appUserRepository = appUserRepository;
        this.taskMapper = taskMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDTO> search(TaskStatus status, Long participantId, Long eventId, Boolean overdueOnly) {
        Specification<Task> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (participantId != null) {
                predicates.add(cb.equal(root.get("participant").get("id"), participantId));
            }
            if (eventId != null) {
                predicates.add(cb.equal(root.get("event").get("id"), eventId));
            }
            if (Boolean.TRUE.equals(overdueOnly)) {
                // Overdue means open AND past its deadline; a done task is never overdue.
                predicates.add(cb.equal(root.get("status"), TaskStatus.OPEN));
                predicates.add(cb.isNotNull(root.get("dueAt")));
                predicates.add(cb.lessThan(root.get("dueAt"), LocalDateTime.now()));
            }
            return predicates.isEmpty() ? null : cb.and(predicates.toArray(new Predicate[0]));
        };

        return taskRepository.findAll(spec).stream()
                .map(taskMapper::toDto)
                .toList();
    }

    @Override
    public TaskDTO create(TaskDTO dto) {
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title is required");
        }
        Task task = new Task();
        task.setStatus(dto.getStatus() != null ? dto.getStatus() : TaskStatus.OPEN);
        task.setPriority(dto.getPriority() != null ? dto.getPriority() : TaskPriority.NORMAL);
        applyEditableFields(task, dto);
        return taskMapper.toDto(taskRepository.save(task));
    }

    @Override
    public TaskDTO update(Long id, TaskDTO dto) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        TaskStatus previous = task.getStatus();
        if (dto.getStatus() != null) {
            task.setStatus(dto.getStatus());
        }
        if (dto.getPriority() != null) {
            task.setPriority(dto.getPriority());
        }
        applyEditableFields(task, dto);

        // Stamp the moment it was finished, and clear it if it is reopened.
        if (task.getStatus() == TaskStatus.DONE && previous != TaskStatus.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        } else if (task.getStatus() != TaskStatus.DONE) {
            task.setCompletedAt(null);
        }

        return taskMapper.toDto(taskRepository.save(task));
    }

    private void applyEditableFields(Task task, TaskDTO dto) {
        if (dto.getTitle() != null) {
            task.setTitle(dto.getTitle());
        }
        if (dto.getNotes() != null) {
            task.setNotes(dto.getNotes().isBlank() ? null : dto.getNotes());
        }
        task.setDueAt(dto.getDueAt());

        task.setParticipant(dto.getParticipantId() == null ? null
                : participantRepository.findById(dto.getParticipantId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown participant")));

        task.setEvent(dto.getEventId() == null ? null
                : eventRepository.findById(dto.getEventId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown event")));

        task.setAssignee(dto.getAssigneeId() == null ? null
                : appUserRepository.findById(dto.getAssigneeId().intValue())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown user")));
    }

    @Override
    public boolean delete(Long id) {
        if (!taskRepository.existsById(id)) {
            return false;
        }
        taskRepository.deleteById(id);
        return true;
    }
}
