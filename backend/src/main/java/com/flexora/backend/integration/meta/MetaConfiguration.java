package com.flexora.backend.integration.meta;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Records need constructor binding, which this switches on. */
@Configuration
@EnableConfigurationProperties(MetaProperties.class)
public class MetaConfiguration {
}
