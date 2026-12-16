package com.flexora.backend.integration.meta;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(MetaProperties.class)
public class MetaConfiguration {
}
