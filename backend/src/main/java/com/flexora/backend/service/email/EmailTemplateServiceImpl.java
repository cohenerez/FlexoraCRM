package com.flexora.backend.service.email;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import com.flexora.backend.repository.EmailTemplateRepository;
import com.flexora.backend.entity.EmailTemplate;
import com.flexora.backend.entity.User;
import com.flexora.backend.service.user.UserService;
import com.flexora.backend.util.AuthenticationUtils;

import java.util.List;

@Service
public class EmailTemplateServiceImpl implements EmailTemplateService {

    private final EmailTemplateRepository emailTemplateRepository;
    private final AuthenticationUtils authenticationUtils;
    private final UserService userService;

    public EmailTemplateServiceImpl(EmailTemplateRepository emailTemplateRepository, AuthenticationUtils authenticationUtils, UserService userService) {
        this.emailTemplateRepository = emailTemplateRepository;
        this.authenticationUtils = authenticationUtils;
        this.userService = userService;
    }


    @Override
    public EmailTemplate findByTemplateId(int id) {
        return emailTemplateRepository.findByTemplateId(id);
    }

    @Override
    public EmailTemplate findByName(String name) {
        return emailTemplateRepository.findByName(name);
    }

    @Override
    public List<EmailTemplate> getAllTemplates() {
        return emailTemplateRepository.findAll();
    }

    @Override
    public void save(EmailTemplate emailTemplate, Authentication authentication) {
        int userId = authenticationUtils.getLoggedInUserId(authentication);
        if (userId == -1) {
            throw new UsernameNotFoundException("User not found");
        }
        User user = userService.findById(userId);
        emailTemplate.setUser(user);
        emailTemplateRepository.save(emailTemplate);
    }

    @Override
    public List<EmailTemplate> findByUserId(int userId) {
        return emailTemplateRepository.findByUserId(userId);
    }

    @Override
    public void delete(int id) {
        EmailTemplate emailTemplate = emailTemplateRepository.findByTemplateId(id);
        emailTemplateRepository.delete(emailTemplate);
    }
}
