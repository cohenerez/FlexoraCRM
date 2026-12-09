package com.flexora.backend.service.email;

import org.springframework.security.core.Authentication;
import com.flexora.backend.entity.EmailTemplate;

import java.util.List;

public interface EmailTemplateService {
    public EmailTemplate findByTemplateId(int id);

    public EmailTemplate findByName(String name);

    public List<EmailTemplate> getAllTemplates();

    public void save(EmailTemplate emailTemplate, Authentication authentication);

    public List<EmailTemplate> findByUserId(int userId);

    public void delete(int id);
}
