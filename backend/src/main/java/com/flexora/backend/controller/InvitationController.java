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

import com.flexora.backend.dto.BulkInviteRequest;
import com.flexora.backend.dto.InvitationDTO;
import com.flexora.backend.dto.MetPairDTO;
import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.service.InvitationService;
import com.flexora.backend.service.ParticipantService;

@RestController
public class InvitationController {

    private final InvitationService invitationService;
    private final ParticipantService participantService;

    public InvitationController(InvitationService invitationService,
                                ParticipantService participantService) {
        this.invitationService = invitationService;
        this.participantService = participantService;
    }

    /**
     * Who can still be added to this event. Each candidate carries metGuests:
     * how many people already on the list they have met before, so the warning
     * is visible while choosing rather than after inviting.
     */
    @GetMapping("/api/events/{eventId}/candidates")
    public List<ParticipantDTO> candidates(@PathVariable Long eventId,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(required = false) Gender gender,
                                           @RequestParam(required = false) String city,
                                           @RequestParam(required = false) Integer ageMin,
                                           @RequestParam(required = false) Integer ageMax) {
        return participantService.findEventCandidates(eventId, q, gender, city, ageMin, ageMax);
    }

    /** The guest list of one event. */
    @GetMapping("/api/events/{eventId}/invitations")
    public List<InvitationDTO> byEvent(@PathVariable Long eventId) {
        return invitationService.findByEvent(eventId);
    }

    /**
     * Pairs on this guest list who have already attended an event together.
     * This is the duplicate-pair warning for the invitation screen.
     */
    @GetMapping("/api/events/{eventId}/met-pairs")
    public List<MetPairDTO> metPairs(@PathVariable Long eventId) {
        return invitationService.findMetPairs(eventId);
    }

    /** Add a whole selection to an event in one call. */
    @PostMapping("/api/events/{eventId}/invitations")
    public ResponseEntity<List<InvitationDTO>> inviteMany(@PathVariable Long eventId,
                                                          @RequestBody BulkInviteRequest request) {
        List<InvitationDTO> created =
                invitationService.inviteMany(eventId, request.participantIds(), request.channel());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** Every event this participant has been invited to. */
    @GetMapping("/api/participants/{participantId}/invitations")
    public List<InvitationDTO> byParticipant(@PathVariable Long participantId) {
        return invitationService.findByParticipant(participantId);
    }

    @PatchMapping("/api/invitations/{id}")
    public InvitationDTO updateStatus(@PathVariable Long id,
                                      @RequestParam InvitationStatus status) {
        return invitationService.updateStatus(id, status);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/invitations/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return invitationService.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
