package com.flexora.backend.integration.google;


public enum GoogleScope {


    OPENID("openid"),

    EMAIL("https://www.googleapis.com/auth/userinfo.email"),
    PROFILE("https://www.googleapis.com/auth/userinfo.profile"),


    GMAIL_READ("https://www.googleapis.com/auth/gmail.readonly"),

    GMAIL_SEND("https://www.googleapis.com/auth/gmail.send"),

    DRIVE_FILE("https://www.googleapis.com/auth/drive.file"),


    DRIVE_READ("https://www.googleapis.com/auth/drive.readonly"),

    CALENDAR("https://www.googleapis.com/auth/calendar"),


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
