package com.flexora.backend.service.serviceImpl;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.integration.sms.IsraeliPhone;
import com.flexora.backend.integration.sms.SmsRejectedException;
import com.flexora.backend.integration.spi.SmsGateway;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Invitation;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.service.InvitationSmsService;


@Service
public class InvitationSmsServiceImpl implements InvitationSmsService {

    private static final Logger log = LoggerFactory.getLogger(InvitationSmsServiceImpl.class);

    private final InvitationRepository invitationRepository;
    private final EventRepository eventRepository;
    private final SmsGateway smsGateway;

    public InvitationSmsServiceImpl(InvitationRepository invitationRepository,
                                    EventRepository eventRepository,
                                    SmsGateway smsGateway) {
        this.invitationRepository = invitationRepository;
        this.eventRepository = eventRepository;
        this.smsGateway = smsGateway;
    }

    @Override
    public boolean isConfigured() {
        return smsGateway.isConfigured();
    }

    @Override
    @Transactional
    public Map<String, Object> sendForEvent(Long eventId, String template) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        if (!smsGateway.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No SMS provider is configured");
        }

        Map<String, Object> report = send(event, template);
        event.setInvitesSentAt(LocalDateTime.now());
        eventRepository.save(event);
        return report;
    }


    @Scheduled(fixedDelayString = "${app.sms.sweep-interval:PT1M}")
    @Transactional
    public void sendDueInvitations() {
        if (!smsGateway.isConfigured()) {
            return;
        }

        List<Event> due = eventRepository.findDueForInvites(LocalDateTime.now());
        for (Event event : due) {
            try {
                Map<String, Object> report = send(event, null);
                event.setInvitesSentAt(LocalDateTime.now());
                eventRepository.save(event);
                log.info("Sent invitations for event {}: {}", event.getId(), report);
            } catch (RuntimeException e) {
               log.error("Could not send invitations for event {}: {}", event.getId(), e.getMessage());
            }
        }
    }

    private Map<String, Object> send(Event event, String template) {
        int sent = 0;
        int skippedNoConsent = 0;
        int skippedNoPhone = 0;
        int skippedAlreadySent = 0;
        int failed = 0;

        for (Invitation invitation : invitationRepository.findByEventIdOrderByInvitedAtAsc(event.getId())) {
            if (invitation.getSmsSentAt() != null) {
                skippedAlreadySent++;
                continue;
            }
            if (!invitation.getParticipant().isMarketingConsent()) {
                skippedNoConsent++;
                continue;
            }
            if (!IsraeliPhone.isSendable(invitation.getParticipant().getPhone())) {
                skippedNoPhone++;
                continue;
            }

            String text = render(template, event, invitation);
            String reference = "event-" + event.getId() + "-invitation-" + invitation.getId();
            try {
                smsGateway.send(invitation.getParticipant().getPhone(), text, reference);
                invitation.setSmsSentAt(LocalDateTime.now());
                invitation.setSmsError(null);
                sent++;
            } catch (SmsRejectedException e) {
                invitation.setSmsError(trim(e.getMessage()));
                invitation.setSmsSentAt(LocalDateTime.now());
                failed++;
            } catch (RuntimeException e) {
                invitation.setSmsError(trim(e.getMessage()));
                failed++;
            }
            invitationRepository.save(invitation);
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("sent", sent);
        report.put("failed", failed);
        report.put("skippedNoConsent", skippedNoConsent);
        report.put("skippedNoPhone", skippedNoPhone);
        report.put("skippedAlreadySent", skippedAlreadySent);
        return report;
    }

    private static String render(String template, Event event, Invitation invitation) {
        String text = template == null || template.isBlank()
                ? "היי {שם}, יש מפגש בתאריך {תאריך}{מיקום}. מעוניין/ת שאשמור מקום?"
                : template;
        String place = event.getLocation() == null || event.getLocation().isBlank()
                ? ""
                : " ב" + event.getLocation();
        return text
                .replace("{שם}", invitation.getParticipant().getFullName())
                .replace("{מפגש}", event.getTitle() == null ? "" : event.getTitle())
                .replace("{תאריך}", event.getStartsAt() == null ? "" : event.getStartsAt().toString())
                .replace("{מיקום}", place);
    }

    private static String trim(String message) {
        if (message == null) {
            return "שליחה נכשלה";
        }
        return message.length() > 300 ? message.substring(0, 300) : message;
    }
}
