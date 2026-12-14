package com.flexora.backend.integration.google;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties(prefix = "app.google")
@Getter
@Setter
public class GoogleOAuthProperties {

    private boolean requestGmailRead = false;
    private boolean requestDriveRead = false;

    private String clientId;
    private String clientSecret;

    private String redirectUri = "http://localhost:8080/api/google/callback";

    private String frontendReturnUri = "http://localhost:3000/settings";

    public boolean configured() {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }
}
