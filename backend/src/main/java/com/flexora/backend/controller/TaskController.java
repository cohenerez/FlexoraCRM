package com.flexora.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.dto.TaskRequest;
import com.flexora.backend.model.TaskStatus;
import com.flexora.backend.service.TaskService;

@RestController
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** Omit status for everything; pass OPEN or DONE to narrow it. */
    @GetMapping("/api/tasks")
    public List<TaskDTO> list(@RequestParam(required = false) TaskStatus status) {
        return taskService.find(status);
    }

    /** Open and overdue counts, cheap enough to poll from the navigation. */
    @GetMapping("/api/tasks/summary")
    public Map<String, Long> summary() {
        return taskService.summary();
    }

    @GetMapping("/api/participants/{participantId}/tasks")
    public List<TaskDTO> byParticipant(@PathVariable Long participantId) {
        return taskService.findByParticipant(participantId);
    }

    @GetMapping("/api/events/{eventId}/tasks")
    public List<TaskDTO> byEvent(@PathVariable Long eventId) {
        return taskService.findByEvent(eventId);
    }

    @GetMapping("/api/pairings/{pairingId}/tasks")
    public List<TaskDTO> byPairing(@PathVariable Long pairingId) {
        return taskService.findByPairing(pairingId);
    }

    @PostMapping("/api/tasks")
    public ResponseEntity<TaskDTO> create(@RequestBody TaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.create(request));
    }

    @PatchMapping("/api/tasks/{id}")
    public TaskDTO update(@PathVariable Long id, @RequestBody TaskRequest request) {
        return taskService.update(id, request);
    }

    /** Ticking the box. Separate so the screen does not have to know the next state. */
    @PostMapping("/api/tasks/{id}/toggle")
    public TaskDTO toggle(@PathVariable Long id) {
        return taskService.toggle(id);
    }

    @DeleteMapping("/api/tasks/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return taskService.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
