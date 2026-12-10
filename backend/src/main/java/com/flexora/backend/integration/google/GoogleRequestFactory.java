package com.flexora.backend.integration.google;

import java.io.IOException;
import java.util.Set;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpRequestFactory;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;


@Component
public class GoogleRequestFactory {

    private final GoogleOAuthService oauthService;
    private final HttpTransport transport;

    public GoogleRequestFactory(GoogleOAuthService oauthService) throws Exception {
        this.oauthService = oauthService;
        this.transport = GoogleNetHttpTransport.newTrustedTransport();
    }

    public HttpRequestFactory authorizedFor(Integer appUserId, Set<GoogleScope> required) {
        GoogleConnection connection = oauthService.connectionOf(appUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Google account is not connected"));

        for (GoogleScope scope : required) {
            if (!connection.hasScope(scope)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "The Google connection is missing the " + scope.name()
                                + " permission. Reconnect and approve it.");
            }
        }

        final String accessToken;
        try {
            accessToken = oauthService.freshAccessToken(connection);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not refresh the Google access token", e);
        }

        return transport.createRequestFactory(request -> {
            request.getHeaders().setAuthorization("Bearer " + accessToken);
            request.setParser(new com.google.api.client.json.JsonObjectParser(
                    GsonFactory.getDefaultInstance()));
            request.setThrowExceptionOnExecuteError(true);
        });
    }
}
