package com.flexora.backend.integration.google.gmail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;

import com.google.api.client.http.ByteArrayContent;
import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpRequestFactory;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.integration.google.GoogleJson;
import com.flexora.backend.integration.google.GoogleRequestFactory;
import com.flexora.backend.integration.google.GoogleScope;
import com.flexora.backend.integration.spi.MailGateway;
import com.flexora.backend.integration.spi.model.MailMessage;
import com.flexora.backend.integration.spi.model.MailSummary;
import com.flexora.backend.integration.spi.model.OutgoingMail;

/**
 * Gmail behind {@link MailGateway}.
 *
 * Talks to the REST API over google-http-client rather than the generated
 * client library, which keeps the dependency list to what is already here.
 */
@Component
public class GmailMailGateway implements MailGateway {

    private static final String BASE = "https://gmail.googleapis.com/gmail/v1/users/me";

    private final GoogleRequestFactory requestFactory;

    public GmailMailGateway(GoogleRequestFactory requestFactory) {
        this.requestFactory = requestFactory;
    }

    @Override
    public List<MailSummary> list(Integer appUserId, String query, int limit) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.GMAIL_READ));
        try {
            GenericUrl url = new GenericUrl(BASE + "/messages");
            url.put("maxResults", Math.min(Math.max(limit, 1), 100));
            if (query != null && !query.isBlank()) {
                url.put("q", query);
            }
            JsonObject listing = GoogleJson.parse(http.buildGetRequest(url).execute());

            JsonArray ids = listing.getAsJsonArray("messages");
            if (ids == null) {
                return List.of();
            }

            // The list call returns ids only, so each message is fetched again
            // in metadata form. Full bodies here would be wasteful.
            List<MailSummary> summaries = new ArrayList<>();
            for (JsonElement element : ids) {
                String id = GoogleJson.string(element.getAsJsonObject(), "id");
                GenericUrl messageUrl = new GenericUrl(BASE + "/messages/" + id);
                messageUrl.put("format", "metadata");
                messageUrl.set("metadataHeaders", List.of("From", "Subject", "Date"));

                JsonObject message = GoogleJson.parse(http.buildGetRequest(messageUrl).execute());
                summaries.add(new MailSummary(
                        id,
                        GoogleJson.string(message, "threadId"),
                        header(message, "From"),
                        header(message, "Subject"),
                        GoogleJson.string(message, "snippet"),
                        internalDate(message),
                        labels(message).contains("UNREAD")));
            }
            return summaries;
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    @Override
    public MailMessage get(Integer appUserId, String messageId) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.GMAIL_READ));
        try {
            GenericUrl url = new GenericUrl(BASE + "/messages/" + messageId);
            url.put("format", "full");
            JsonObject message = GoogleJson.parse(http.buildGetRequest(url).execute());

            return new MailMessage(
                    messageId,
                    GoogleJson.string(message, "threadId"),
                    header(message, "From"),
                    List.of(header(message, "To") == null ? "" : header(message, "To")),
                    header(message, "Subject"),
                    plainTextBody(message.getAsJsonObject("payload")),
                    internalDate(message));
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    @Override
    public void send(Integer appUserId, OutgoingMail mail) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.GMAIL_SEND));
        try {
            String raw = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(rfc822(mail).getBytes(StandardCharsets.UTF_8));

            JsonObject body = new JsonObject();
            body.addProperty("raw", raw);

            http.buildPostRequest(
                    new GenericUrl(BASE + "/messages/send"),
                    new ByteArrayContent("application/json", body.toString().getBytes(StandardCharsets.UTF_8)))
                    .execute()
                    .disconnect();
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    /**
     * Built by hand rather than with jakarta.mail: the subject needs RFC 2047
     * encoding for Hebrew, and that is three lines, while the mail dependency
     * pair in this project has mismatched API and implementation versions.
     */
    private String rfc822(OutgoingMail mail) {
        String subject = "=?UTF-8?B?" + Base64.getEncoder()
                .encodeToString(nullSafe(mail.subject()).getBytes(StandardCharsets.UTF_8)) + "?=";
        return "To: " + String.join(", ", mail.to()) + "\r\n"
                + "Subject: " + subject + "\r\n"
                + "MIME-Version: 1.0\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: 8bit\r\n"
                + "\r\n"
                + nullSafe(mail.body());
    }

    private String header(JsonObject message, String name) {
        JsonObject payload = message.getAsJsonObject("payload");
        if (payload == null) {
            return null;
        }
        JsonArray headers = payload.getAsJsonArray("headers");
        if (headers == null) {
            return null;
        }
        for (JsonElement element : headers) {
            JsonObject header = element.getAsJsonObject();
            if (name.equalsIgnoreCase(GoogleJson.string(header, "name"))) {
                return GoogleJson.string(header, "value");
            }
        }
        return null;
    }

    /** Walks the MIME tree for the first text/plain part. */
    private String plainTextBody(JsonObject payload) {
        if (payload == null) {
            return "";
        }
        String mimeType = GoogleJson.string(payload, "mimeType");
        JsonObject body = payload.getAsJsonObject("body");
        String data = GoogleJson.string(body, "data");

        if ("text/plain".equals(mimeType) && data != null) {
            return new String(Base64.getUrlDecoder().decode(data), StandardCharsets.UTF_8);
        }
        JsonArray parts = payload.getAsJsonArray("parts");
        if (parts != null) {
            for (JsonElement part : parts) {
                String found = plainTextBody(part.getAsJsonObject());
                if (!found.isEmpty()) {
                    return found;
                }
            }
        }
        return data == null ? "" : new String(Base64.getUrlDecoder().decode(data), StandardCharsets.UTF_8);
    }

    private List<String> labels(JsonObject message) {
        JsonArray array = message.getAsJsonArray("labelIds");
        if (array == null) {
            return List.of();
        }
        List<String> labels = new ArrayList<>();
        array.forEach(element -> labels.add(element.getAsString()));
        return labels;
    }

    private Instant internalDate(JsonObject message) {
        Long millis = GoogleJson.number(message, "internalDate");
        return millis == null ? null : Instant.ofEpochMilli(millis);
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private ResponseStatusException gatewayError(IOException e) {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Gmail request failed: " + e.getMessage(), e);
    }
}
