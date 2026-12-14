package com.flexora.backend.integration.sms;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.flexora.backend.integration.spi.SmsGateway;

@Component
@ConditionalOnProperty(prefix = "sms", name = "provider", havingValue = "none", matchIfMissing = true)
public class DisabledSmsGateway implements SmsGateway {

    @Override
    public boolean isConfigured() {
        return false;
    }

    @Override
    public void send(String phone, String text, String reference) {
        throw new SmsDeliveryException("No SMS provider is configured (set sms.provider)");
    }
}
