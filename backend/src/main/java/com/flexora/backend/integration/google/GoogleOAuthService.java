package com.flexora.backend.integration.google;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeRequestUrl;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleRefreshTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flexora.backend.model.AppUser;
import com.flexora.backend.repository.AppUserRepository;

/**
 * The OAuth dance and nothing else: build the consent URL, swap the code for
 * tokens, keep the access token fresh, disconnect.
 *
 * Capability services never touch this class; they ask
 * {@link GoogleRequestFactory} for an authorised request factory.
 */
@Service
public class GoogleOAuthService {

    private static final Logger logger = LoggerFactory.getLogger(GoogleOAuthService.class);

    private final GoogleOAuthProperties properties;
    private final GoogleConnectionRepository connectionRepository;
    private final AppUserRepository appUserRepository;
    private final TokenCipher tokenCipher;

    private final HttpTransport transport;
    private final JsonFactory jsonFactory = GsonFactory.getDefaultInstance();

    public GoogleOAuthService(GoogleOAuthProperties properties,
                              GoogleConnectionRepository connectionRepository,
                              AppUserRepository appUserRepository,
                              TokenCipher tokenCipher) throws Exception {
        this.properties = properties;
        this.connectionRepository = connectionRepository;
        this.appUserRepository = appUserRepository;
        this.tokenCipher = tokenCipher;
        this.transport = GoogleNetHttpTransport.newTrustedTransport();
    }

    public boolean configured() {
        return properties.configured();
    }

    /** The URL to send the browser to. state carries the user id back to us. */
    public String consentUrl(Integer appUserId, Set<GoogleScope> scopes) {
        List<String> scopeUris = scopes.stream().map(GoogleScope::uri).toList();
        return new GoogleAuthorizationCodeRequestUrl(
                properties.getClientId(), properties.getRedirectUri(), scopeUris)
                // offline + consent is what makes Google hand back a refresh
                // token; without both, a reconnect returns only an access token.
                .setAccessType("offline")
                .setApprovalPrompt("force")
                .setState(String.valueOf(appUserId))
                .build();
    }

    @Transactional
    public GoogleConnection exchangeCode(Integer appUserId, String code) throws IOException {
        GoogleTokenResponse response = new GoogleAuthorizationCodeTokenRequest(
                transport, jsonFactory,
                properties.getClientId(), properties.getClientSecret(),
                code, properties.getRedirectUri())
                .execute();

        AppUser user = appUserRepository.findById(appUserId)
                .orElseThrow(() -> new IllegalStateException("Unknown user in OAuth state"));

        GoogleConnection connection = connectionRepository.findByAppUserId(appUserId)
                .orElseGet(GoogleConnection::new);
        connection.setAppUser(user);
        connection.setAccessTokenEncrypted(tokenCipher.encrypt(response.getAccessToken()));

        // Google omits the refresh token on re-consent in some flows: keep the
        // one already stored rather than wiping it.
        if (response.getRefreshToken() != null) {
            connection.setRefreshTokenEncrypted(tokenCipher.encrypt(response.getRefreshToken()));
        }
        connection.setAccessTokenExpiresAt(expiryOf(response));
        connection.setGrantedScopes(response.getScope());
        connection.setConnectedAt(Instant.now());

        String googleEmail = emailOf(response);
        if (googleEmail != null) {
            connection.setGoogleEmail(googleEmail);
        }

        return connectionRepository.save(connection);
    }

    /** Returns a usable access token, refreshing first when it is about to expire. */
    @Transactional
    public String freshAccessToken(GoogleConnection connection) throws IOException {
        if (!connection.accessTokenExpired()) {
            return tokenCipher.decrypt(connection.getAccessTokenEncrypted());
        }
        String refreshToken = tokenCipher.decrypt(connection.getRefreshTokenEncrypted());
        if (refreshToken == null) {
            throw new IllegalStateException("No refresh token stored; the user must reconnect");
        }

        GoogleTokenResponse response = new GoogleRefreshTokenRequest(
                transport, jsonFactory, refreshToken,
                properties.getClientId(), properties.getClientSecret())
                .execute();

        connection.setAccessTokenEncrypted(tokenCipher.encrypt(response.getAccessToken()));
        connection.setAccessTokenExpiresAt(expiryOf(response));
        connectionRepository.save(connection);
        logger.debug("Refreshed Google access token for user {}", connection.getAppUser().getId());

        return response.getAccessToken();
    }

    @Transactional(readOnly = true)
    public Optional<GoogleConnection> connectionOf(Integer appUserId) {
        return connectionRepository.findByAppUserId(appUserId);
    }

    @Transactional
    public void disconnect(Integer appUserId) {
        connectionRepository.deleteByAppUserId(appUserId);
    }

    public Set<GoogleScope> grantedScopes(GoogleConnection connection) {
        if (connection.getGrantedScopes() == null) {
            return Set.of();
        }
        return java.util.Arrays.stream(connection.getGrantedScopes().split("\\s+"))
                .map(GoogleScope::fromUri)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private Instant expiryOf(GoogleTokenResponse response) {
        Long seconds = response.getExpiresInSeconds();
        return Instant.now().plusSeconds(seconds == null ? 3600 : seconds);
    }

    /**
     * The address of the account that just granted consent, read from the
     * id_token that comes back with the code exchange. Returns null rather
     * than failing: the connection itself is still valid without it, and the
     * status endpoint already treats a missing address as empty.
     */
    private String emailOf(GoogleTokenResponse response) {
        try {
            GoogleIdToken idToken = response.parseIdToken();
            return idToken == null ? null : idToken.getPayload().getEmail();
        } catch (IOException | IllegalArgumentException e) {
            logger.warn("Could not read the Google address from the id_token: {}", e.getMessage());
            return null;
        }
    }
}
