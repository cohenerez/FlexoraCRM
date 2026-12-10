package com.flexora.backend.integration.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.integration.spi.MailGateway;
import com.flexora.backend.integration.spi.model.MailMessage;
import com.flexora.backend.integration.spi.model.MailSummary;
import com.flexora.backend.integration.spi.model.OutgoingMail;
import com.flexora.backend.repository.AppUserRepository;

/**
 * Note the dependency: {@link MailGateway}, not Gmail. Changing provider does
 * not touch this file.
 */
@RestController
@RequestMapping("/api/mail")
public class MailController {

    private final MailGateway mailGateway;
    private final AppUserRepository appUserRepository;

    public MailController(MailGateway mailGateway, AppUserRepository appUserRepository) {
        this.mailGateway = mailGateway;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    public List<MailSummary> list(Authentication authentication,
                                  @RequestParam(required = false) String q,
                                  @RequestParam(defaultValue = "20") int limit) {
        return mailGateway.list(userId(authentication), q, limit);
    }

    @GetMapping("/{messageId}")
    public MailMessage get(Authentication authentication, @PathVariable String messageId) {
        return mailGateway.get(userId(authentication), messageId);
    }

    @PostMapping("/send")
    public ResponseEntity<Void> send(Authentication authentication, @RequestBody OutgoingMail mail) {
        if (mail.to() == null || mail.to().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one recipient is required");
        }
        mailGateway.send(userId(authentication), mail);
        return ResponseEntity.accepted().build();
    }

    private Integer userId(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return appUserRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .getId();
    }
}
