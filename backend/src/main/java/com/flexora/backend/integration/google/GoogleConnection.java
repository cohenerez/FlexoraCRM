package com.flexora.backend.integration.google;

import java.time.Instant;

import com.flexora.backend.model.AppUser;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One user's Google authorisation.
 *
 * The tokens are stored encrypted: a refresh token is a standing key to that
 * person's mailbox and drive, and a database dump should not hand it over.
 */
@Entity
@Table(name = "google_connections")
@Getter
@Setter
@NoArgsConstructor
public class GoogleConnection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "app_user_id", nullable = false, unique = true)
    private AppUser appUser;

    /** The Google account that was connected, for display. */
    @Column(name = "google_email", length = 255)
    private String googleEmail;

    @Column(name = "access_token_enc", columnDefinition = "text", nullable = false)
    private String accessTokenEncrypted;

    @Column(name = "refresh_token_enc", columnDefinition = "text")
    private String refreshTokenEncrypted;

    @Column(name = "access_token_expires_at")
    private Instant accessTokenExpiresAt;

    /** Space separated scope URIs actually granted, which may be fewer than asked. */
    @Column(name = "granted_scopes", columnDefinition = "text")
    private String grantedScopes;

    @Column(name = "connected_at", nullable = false)
    private Instant connectedAt = Instant.now();

    public boolean hasScope(GoogleScope scope) {
        return grantedScopes != null && grantedScopes.contains(scope.uri());
    }

    public boolean accessTokenExpired() {
        // A minute of slack so a token does not die mid-request.
        return accessTokenExpiresAt == null
                || accessTokenExpiresAt.isBefore(Instant.now().plusSeconds(60));
    }
}
