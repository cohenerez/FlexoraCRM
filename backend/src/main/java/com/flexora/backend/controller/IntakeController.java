package com.flexora.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flexora.backend.dto.IntakeSubmissionDTO;
import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.service.IntakeService;

/** The review queue: what came in, and what Efrat decides about it. */
@RestController
@RequestMapping("/api/intake")
public class IntakeController {

    private final IntakeService intake;

    public IntakeController(IntakeService intake) {
        this.intake = intake;
    }

    @GetMapping
    public List<IntakeSubmissionDTO> list(@RequestParam(required = false) IntakeStatus status) {
        return intake.list(status);
    }

    /** For the navigation badge: how many are waiting. */
    @GetMapping("/pending-count")
    public long pendingCount() {
        return intake.pendingCount();
    }

    @PostMapping("/{id}/create")
    public ResponseEntity<IntakeSubmissionDTO> create(@PathVariable Long id,
                                                      @RequestBody(required = false) ParticipantDTO overrides) {
        return ResponseEntity.ok(intake.createParticipant(id, overrides));
    }

    @PostMapping("/{id}/apply/{participantId}")
    public ResponseEntity<IntakeSubmissionDTO> apply(@PathVariable Long id,
                                                     @PathVariable Long participantId) {
        return ResponseEntity.ok(intake.applyToParticipant(id, participantId));
    }

    @PostMapping("/{id}/dismiss")
    public ResponseEntity<IntakeSubmissionDTO> dismiss(@PathVariable Long id) {
        return ResponseEntity.ok(intake.dismiss(id));
    }
}
