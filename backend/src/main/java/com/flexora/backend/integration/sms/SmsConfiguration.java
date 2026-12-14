package com.flexora.backend.integration.sms;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;


@Configuration
@EnableConfigurationProperties(PulseemProperties.class)
public class SmsConfiguration {
}
