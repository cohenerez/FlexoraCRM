package com.flexora.backend.service.settings;

import org.springframework.stereotype.Service;
import com.flexora.backend.entity.settings.TicketEmailSettings;
import com.flexora.backend.repository.settings.TicketEmailSettingsRepository;

@Service
public class TicketEmailSettingsService {

    private final TicketEmailSettingsRepository ticketEmailSettingsRepository;

    public TicketEmailSettingsService(TicketEmailSettingsRepository ticketEmailSettingsRepository) {
        this.ticketEmailSettingsRepository = ticketEmailSettingsRepository;
    }

    public void save(TicketEmailSettings ticketEmailSettings) {
        ticketEmailSettingsRepository.save(ticketEmailSettings);
    }

    public TicketEmailSettings findByUserId(int userId) {
        return ticketEmailSettingsRepository.findByUserId(userId);
    }

    public TicketEmailSettings findByCustomerId(int customerId) {
        return ticketEmailSettingsRepository.findByCustomerLoginInfoId(customerId);
    }
}
