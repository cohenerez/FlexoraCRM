package com.flexora.backend.service.settings;

import org.springframework.stereotype.Service;
import com.flexora.backend.entity.settings.LeadEmailSettings;
import com.flexora.backend.repository.settings.LeadEmailSettingsRepository;

@Service
public class LeadEmailSettingsService {

    private final LeadEmailSettingsRepository leadEmailSettingsRepository;

    public LeadEmailSettingsService(LeadEmailSettingsRepository leadEmailSettingsRepository) {
        this.leadEmailSettingsRepository = leadEmailSettingsRepository;
    }

    public void save(LeadEmailSettings leadEmailSettings) {
        leadEmailSettingsRepository.save(leadEmailSettings);
    }

    public LeadEmailSettings findByUserId(int userId) {
        return leadEmailSettingsRepository.findByUserId(userId);
    }

    public LeadEmailSettings findByCustomerId(int customerId) {
        return leadEmailSettingsRepository.findByCustomerLoginInfoId(customerId);
    }
}
