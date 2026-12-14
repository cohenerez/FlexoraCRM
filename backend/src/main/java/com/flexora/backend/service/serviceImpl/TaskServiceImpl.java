package com.flexora.backend.service.serviceImpl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.dto.TaskRequest;
import com.flexora.backend.mapper.TaskMapper;
import com.flexora.backend.model.Task;
import com.flexora.backend.model.TaskPriority;
import com.flexora.backend.model.TaskStatus;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.repository.TaskRepository;
import com.flexora.backend.service.TaskService;

@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final ParticipantRepository participantRepository;
    private final EventRepository eventRepository;
    private final PairingRepository pairingRepository;
    private final TaskMapper taskMapper;

    public TaskServiceImpl(TaskRepository taskRepository,
                           ParticipantRepository participantRepository,
                           EventRepository eventRepository,
                           PairingRepository pairingRepository,
                           TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.participantRepository = participantRepository;
        this.eventRepository = eventRepository;
        this.pairingRepository = pairingRepository;
        this.taskMapper = taskMapper;
    }


    private static final Comparator<Task> WORKING_ORDER =
            Comparator.comparing(Task::getDueOn, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(task -> switch (task.getPriority()) {
                        case HIGH -> 0;
                        case NORMAL -> 1;
                        case LOW -> 2;
                    })
                    .thenComparing(Task::getCreatedAt,
                            Comparator.nullsLast(Comparator.reverseOrder()));

    private List<TaskDTO> sorted(List<Task> tasks) {
        return tasks.stream().sorted(WORKING_ORDER).map(taskMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDTO> find(TaskStatus status) {
        return sorted(status == null ? taskRepository.findAll() : taskRepository.findByStatus(status));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDTO> findByParticipant(Long participantId) {
        return sorted(taskRepository.findByParticipantId(participantId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDTO> findByEvent(Long eventId) {
        return sorted(taskRepository.findByEventId(eventId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskDTO> findByPairing(Long pairingId) {
        return sorted(taskRepository.findByPairingId(pairingId));
    }

    @Override
    public TaskDTO create(TaskRequest request) {
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A task needs a title");
        }

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setNotes(blankToNull(request.getNotes()));
        task.setStatus(request.getStatus() == null ? TaskStatus.OPEN : request.getStatus());
        task.setPriority(request.getPriority() == null ? TaskPriority.NORMAL : request.getPriority());
        task.setDueOn(request.getDueOn());
        applyLinks(task, request);

        if (task.getStatus() == TaskStatus.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        }

        return taskMapper.toDto(taskRepository.save(task));
    }

    @Override
    public TaskDTO update(Long id, TaskRequest request) {
        Task task = require(id);
        if (request == null) {
            return taskMapper.toDto(task);
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            task.setTitle(request.getTitle().trim());
        }
        if (request.getNotes() != null) {
            task.setNotes(blankToNull(request.getNotes()));
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getDueOn() != null) {
            task.setDueOn(request.getDueOn());
        }
        if (request.getStatus() != null) {
            applyStatus(task, request.getStatus());
        }
        applyLinks(task, request);

        return taskMapper.toDto(taskRepository.save(task));
    }

    @Override
    public TaskDTO toggle(Long id) {
        Task task = require(id);
        applyStatus(task, task.getStatus() == TaskStatus.DONE ? TaskStatus.OPEN : TaskStatus.DONE);
        return taskMapper.toDto(taskRepository.save(task));
    }

    @Override
    public boolean delete(Long id) {
        if (!taskRepository.existsById(id)) {
            return false;
        }
        taskRepository.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> summary() {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("open", taskRepository.countByStatus(TaskStatus.OPEN));
        counts.put("overdue", taskRepository.countOverdue(TaskStatus.OPEN, LocalDate.now()));
        return counts;
    }


    private void applyStatus(Task task, TaskStatus status) {
        task.setStatus(status);
        task.setCompletedAt(status == TaskStatus.DONE ? LocalDateTime.now() : null);
    }


    private void applyLinks(Task task, TaskRequest request) {
        if (request.getParticipantId() != null) {
            task.setParticipant(request.getParticipantId() == 0 ? null
                    : participantRepository.findById(request.getParticipantId())
                        .orElseThrow(() -> notFound("Participant")));
        }
        if (request.getEventId() != null) {
            task.setEvent(request.getEventId() == 0 ? null
                    : eventRepository.findById(request.getEventId())
                        .orElseThrow(() -> notFound("Event")));
        }
        if (request.getPairingId() != null) {
            task.setPairing(request.getPairingId() == 0 ? null
                    : pairingRepository.findById(request.getPairingId())
                        .orElseThrow(() -> notFound("Pairing")));
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Task require(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
    }

    private static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}
