package com.flexora.backend.integration.google;

/**
 * Every Google permission the application can ask for.
 *
 * Adding a capability means adding a constant here and an adapter that declares
 * it — no existing class changes. That is the whole point of keeping the scopes
 * in one enum instead of scattering raw strings through the services.
 */
public enum GoogleScope {

    // Non-sensitive. Asking for openid is what makes Google return an id_token
    // on the code exchange, which is where the connected address is read from
    // without a second HTTP call and without enabling any extra API.
    OPENID("openid"),

    EMAIL("https://www.googleapis.com/auth/userinfo.email"),
    PROFILE("https://www.googleapis.com/auth/userinfo.profile"),

    // RESTRICTED by Google: requesting this obliges the project to pass OAuth
    // verification plus an annual third-party CASA security assessment,
    // because the application stores tokens on a server. Not requested by
    // default - see GoogleOAuthProperties.requestGmailRead.
    GMAIL_READ("https://www.googleapis.com/auth/gmail.readonly"),

    // Sensitive, but not restricted: verification without a CASA assessment.
    GMAIL_SEND("https://www.googleapis.com/auth/gmail.send"),

    // Non-sensitive. Read and write, limited to the files this application
    // created, which is every file the CRM stores. The default for files.
    DRIVE_FILE("https://www.googleapis.com/auth/drive.file"),

    // RESTRICTED by Google, same obligation as GMAIL_READ. Needed only to
    // reach files the user created outside this application.
    DRIVE_READ("https://www.googleapis.com/auth/drive.readonly"),

    CALENDAR("https://www.googleapis.com/auth/calendar"),

    // Not wired to an adapter yet; declared so the consent screen can be asked
    // for them in one go rather than sending the user through it twice.
    SHEETS("https://www.googleapis.com/auth/spreadsheets"),
    FORMS_RESPONSES("https://www.googleapis.com/auth/forms.responses.readonly");

    private final String uri;

    GoogleScope(String uri) {
        this.uri = uri;
    }

    public String uri() {
        return uri;
    }

    public static GoogleScope fromUri(String uri) {
        for (GoogleScope scope : values()) {
            if (scope.uri.equals(uri)) {
                return scope;
            }
        }
        return null;
    }
}
