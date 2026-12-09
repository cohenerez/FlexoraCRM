package com.flexora.backend.service.settings;

import org.springframework.stereotype.Service;
import com.flexora.backend.entity.settings.ContractEmailSettings;
import com.flexora.backend.repository.settings.ContractEmailSettingsRepository;

@Service
public class ContractEmailSettingsService {

    private final ContractEmailSettingsRepository contractEmailSettingsRepository;

    public ContractEmailSettingsService(ContractEmailSettingsRepository contractEmailSettingsRepository) {
        this.contractEmailSettingsRepository = contractEmailSettingsRepository;
    }

    public void save(ContractEmailSettings contractEmailSettings) {
        contractEmailSettingsRepository.save(contractEmailSettings);
    }

    public ContractEmailSettings findByUserId(int userId) {
        return contractEmailSettingsRepository.findByUserId(userId);
    }

    public ContractEmailSettings findByCustomerId(int customerId) {
        return contractEmailSettingsRepository.findByCustomerLoginInfoId(customerId);
    }
}
