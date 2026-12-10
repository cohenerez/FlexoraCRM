package com.flexora.backend.integration.web;

import java.io.IOException;
import java.net.URI;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.integration.google.GoogleOAuthProperties;
import com.flexora.backend.integration.google.GoogleOAuthService;
import com.flexora.backend.integration.google.GoogleScope;
import com.flexora.backend.model.AppUser;
import com.flexora.backend.repository.AppUserRepository;

/**
 * Connect, inspect and disconnect the signed-in user's Google account.
 *
 * Everything is JSON except the callback, which has to be a redirect because
 * the browser arrives there from Google rather than from our own code.
 */
@RestController
@RequestMapping("/api/google")
public class GoogleConnectionController {

    /**
     * The scopes every connection asks for, in one consent screen so the user
     * is not sent back repeatedly.
     *
     * These three are deliberately the audit-free set: userinfo.email is
     * non-sensitive, gmail.send is sensitive but not restricted, and
     * drive.file is non-sensitive and covers read and write on the files this
     * application created. The two restricted scopes are added only when
     * explicitly switched on in configuration - see GoogleOAuthProperties.
     */
    private static final Set<GoogleScope> BASE_SCOPES = EnumSet.of(
            GoogleScope.OPENID,
            GoogleScope.EMAIL,
            GoogleScope.GMAIL_SEND,
            GoogleScope.DRIVE_FILE);

    private final GoogleOAuthService oauthService;
    private final GoogleOAuthProperties properties;
    private final AppUserRepository appUserRepository;

    public GoogleConnectionController(GoogleOAuthService oauthService,
                                      GoogleOAuthProperties properties,
                                      AppUserRepository appUserRepository) {
        this.oauthService = oauthService;
        this.properties = properties;
        this.appUserRepository = appUserRepository;
    }

    /**
     * Built per request rather than held in a constant, so flipping a property
     * is enough to widen the consent screen - no code change, no redeploy of
     * anything but configuration.
     */
    private Set<GoogleScope> requestedScopes() {
        Set<GoogleScope> scopes = EnumSet.copyOf(BASE_SCOPES);
        if (properties.isRequestGmailRead()) {
            scopes.add(GoogleScope.GMAIL_READ);
        }
        if (properties.isRequestDriveRead()) {
            scopes.add(GoogleScope.DRIVE_READ);
        }
        return scopes;
    }

    @GetMapping("/status")
    public Map<String, Object> status(Authentication authentication) {
        AppUser user = currentUser(authentication);
        return oauthService.connectionOf(user.getId())
                .map(connection -> {
                    Set<GoogleScope> granted = EnumSet.noneOf(GoogleScope.class);
                    granted.addAll(oauthService.grantedScopes(connection));
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("configured", oauthService.configured());
                    body.put("connected", true);
                    body.put("googleEmail",
                            connection.getGoogleEmail() == null ? "" : connection.getGoogleEmail());
                    body.put("connectedAt", connection.getConnectedAt().toString());
                    body.put("scopes", granted.stream().map(Enum::name).toList());
                    body.put("capabilities", capabilities(granted));
                    return body;
                })
                .orElseGet(() -> {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("configured", oauthService.configured());
                    body.put("connected", false);
                    body.put("scopes", List.of());
                    body.put("capabilities", capabilities(EnumSet.noneOf(GoogleScope.class)));
                    return body;
                });
    }

    /**
     * What the UI may actually offer. Reported from the scopes Google granted,
     * not from the ones we asked for, so a user who unticked a permission on
     * the consent screen sees the feature hidden instead of a button that
     * fails. Adding a capability here is the only change a new adapter needs
     * on this side.
     */
    private Map<String, Boolean> capabilities(Set<GoogleScope> granted) {
        Map<String, Boolean> map = new LinkedHashMap<>();
        map.put("mailSend", granted.contains(GoogleScope.GMAIL_SEND));
        map.put("mailRead", granted.contains(GoogleScope.GMAIL_READ));
        map.put("fileWrite", granted.contains(GoogleScope.DRIVE_FILE));
        map.put("fileRead", granted.contains(GoogleScope.DRIVE_FILE)
                || granted.contains(GoogleScope.DRIVE_READ));
        return map;
    }

    /** Returns the URL for the browser to visit; the SPA does the navigating. */
    @PostMapping("/connect")
    public Map<String, String> connect(Authentication authentication) {
        if (!oauthService.configured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google credentials are not configured on the server");
        }
        AppUser user = currentUser(authentication);
        return Map.of("url", oauthService.consentUrl(user.getId(), requestedScopes()));
    }

    /**
     * Google sends the browser here. Not authenticated by our session on purpose:
     * the user id travels in the state parameter, which Google echoes back.
     */
    @GetMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) throws IOException {
        String outcome;
        if (error != null) {
            outcome = "denied";
        } else if (code == null || state == null) {
            outcome = "invalid";
        } else {
            oauthService.exchangeCode(Integer.valueOf(state), code);
            outcome = "connected";
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(properties.getFrontendReturnUri() + "?google=" + outcome))
                .build();
    }

    @DeleteMapping("/connect")
    public ResponseEntity<Void> disconnect(Authentication authentication) {
        oauthService.disconnect(currentUser(authentication).getId());
        return ResponseEntity.noContent().build();
    }

    private AppUser currentUser(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return appUserRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
