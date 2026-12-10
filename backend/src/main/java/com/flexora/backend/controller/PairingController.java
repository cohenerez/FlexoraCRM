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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flexora.backend.dto.PairingDTO;
import com.flexora.backend.dto.PairingRequest;
import com.flexora.backend.model.PairingStatus;
import com.flexora.backend.service.PairingService;

@RestController
public class PairingController {

    private final PairingService pairingService;

    public PairingController(PairingService pairingService) {
        this.pairingService = pairingService;
    }

    @GetMapping("/api/pairings")
    public List<PairingDTO> list(@RequestParam(required = false) PairingStatus status) {
        return pairingService.findAll(status);
    }

    @GetMapping("/api/pairings/{id}")
    public PairingDTO get(@PathVariable Long id) {
        return pairingService.get(id);
    }

    /** Every match this person has been part of, newest first. */
    @GetMapping("/api/participants/{participantId}/pairings")
    public List<PairingDTO> byParticipant(@PathVariable Long participantId) {
        return pairingService.findByParticipant(participantId);
    }

    /** Matches that came out of this evening. */
    @GetMapping("/api/events/{eventId}/pairings")
    public List<PairingDTO> byEvent(@PathVariable Long eventId) {
        return pairingService.findByEvent(eventId);
    }

    @PostMapping("/api/pairings")
    public ResponseEntity<PairingDTO> create(@RequestBody PairingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pairingService.create(request));
    }

    @PatchMapping("/api/pairings/{id}")
    public PairingDTO update(@PathVariable Long id, @RequestBody PairingRequest request) {
        return pairingService.update(id, request);
    }

    /**
     * Separate from a plain status change because it is a disclosure of one
     * person's details to another, and the date it happened is recorded.
     */
    @PostMapping("/api/pairings/{id}/share-details")
    public PairingDTO shareDetails(@PathVariable Long id) {
        return pairingService.shareDetails(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/pairings/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return pairingService.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
