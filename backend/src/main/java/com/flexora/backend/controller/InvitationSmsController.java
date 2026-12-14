package com.flexora.backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.flexora.backend.service.InvitationSmsService;

@RestController
public class InvitationSmsController {

    private final InvitationSmsService invitationSmsService;

    public InvitationSmsController(InvitationSmsService invitationSmsService) {
        this.invitationSmsService = invitationSmsService;
    }

    @GetMapping("/api/sms/status")
    public Map<String, Object> status() {
        return Map.of("configured", invitationSmsService.isConfigured());
    }


    @PostMapping("/api/events/{eventId}/send-sms")
    public Map<String, Object> send(@PathVariable Long eventId,
                                    @RequestBody(required = false) Map<String, String> body) {
        String template = body == null ? null : body.get("template");
        return invitationSmsService.sendForEvent(eventId, template);
    }
}
