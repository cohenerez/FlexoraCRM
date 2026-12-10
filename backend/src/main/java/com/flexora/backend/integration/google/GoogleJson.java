package com.flexora.backend.integration.google;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.api.client.http.HttpResponse;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Small helpers so the adapters read as HTTP calls rather than null checks.
 * Google's JSON omits absent fields entirely, so every read has to tolerate it.
 */
public final class GoogleJson {

    private GoogleJson() {
    }

    public static JsonObject parse(HttpResponse response) throws IOException {
        try (InputStreamReader reader =
                     new InputStreamReader(response.getContent(), StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            return element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
        } finally {
            response.disconnect();
        }
    }

    public static String string(JsonObject object, String field) {
        JsonElement element = object == null ? null : object.get(field);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }

    public static Long number(JsonObject object, String field) {
        String raw = string(object, field);
        try {
            return raw == null ? null : Long.valueOf(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
