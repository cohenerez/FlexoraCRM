package com.flexora.backend.repository.settings;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.flexora.backend.entity.settings.LeadEmailSettings;

@Repository
public interface LeadEmailSettingsRepository extends JpaRepository<LeadEmailSettings,Integer> {
    public LeadEmailSettings findByUserId(int userId);

    public LeadEmailSettings findByCustomerLoginInfoId(int customerId);
}
