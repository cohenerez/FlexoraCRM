package com.flexora.backend.integration.forms;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The shared secret a form script must present. Blank means the door is shut. */
@ConfigurationProperties("intake.form")
public record FormProperties(@DefaultValue("") String secret) {

    public boolean configured() {
        return !secret.isBlank();
    }
}
