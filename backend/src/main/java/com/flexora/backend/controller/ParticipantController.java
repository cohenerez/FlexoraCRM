package com.flexora.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.mapper.ParticipantMapper;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantStatus;
import com.flexora.backend.service.ParticipantService;

@RestController
@RequestMapping("/api/participants")
public class ParticipantController {

    private final ParticipantService participantService;
    private final ParticipantMapper participantMapper;

    public ParticipantController(ParticipantService participantService,
                                 ParticipantMapper participantMapper) {
        this.participantService = participantService;
        this.participantMapper = participantMapper;
    }

    /**
     * Every filter is optional. With none supplied this is simply the full list,
     * which is what the participants table loads with.
     */
    @GetMapping
    public List<ParticipantDTO> search(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) ParticipantStatus status,
                                       @RequestParam(required = false) Gender gender,
                                       @RequestParam(required = false) String city,
                                       @RequestParam(required = false) Integer ageMin,
                                       @RequestParam(required = false) Integer ageMax) {
        return participantService.search(q, status, gender, city, ageMin, ageMax)
                .stream()
                .map(participantMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ParticipantDTO> getById(@PathVariable Long id) {
        return participantService.getById(id)
                .map(participantMapper::toDto)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** Everyone this participant has already attended an event with. */
    @GetMapping("/{id}/met")
    public List<ParticipantDTO> alreadyMet(@PathVariable Long id) {
        return participantService.findAlreadyMet(id);
    }

    /** Candidates for inviting alongside this participant, minus everyone they already met. */
    @GetMapping("/{id}/candidates")
    public List<ParticipantDTO> candidates(@PathVariable Long id,
                                           @RequestParam(required = false) ParticipantStatus status,
                                           @RequestParam(required = false) Gender gender,
                                           @RequestParam(required = false) Integer ageMin,
                                           @RequestParam(required = false) Integer ageMax) {
        return participantService.findCandidatesNotYetMet(id, status, gender, ageMin, ageMax)
                .stream()
                .map(participantMapper::toDto)
                .toList();
    }

    @PostMapping
    public ResponseEntity<ParticipantDTO> create(@RequestBody ParticipantDTO dto) {
        Participant saved = participantService.save(participantMapper.toEntity(dto));
        return ResponseEntity.status(HttpStatus.CREATED).body(participantMapper.toDto(saved));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ParticipantDTO> update(@PathVariable Long id, @RequestBody ParticipantDTO dto) {
        return participantService.update(id, participantMapper.toEntity(dto))
                .map(participantMapper::toDto)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return participantService.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
