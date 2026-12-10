package com.flexora.backend.integration.google.drive;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import com.google.api.client.http.ByteArrayContent;
import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpRequestFactory;
import com.google.api.client.http.HttpResponse;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.integration.google.GoogleJson;
import com.flexora.backend.integration.google.GoogleRequestFactory;
import com.flexora.backend.integration.google.GoogleScope;
import com.flexora.backend.integration.spi.FileGateway;
import com.flexora.backend.integration.spi.model.StoredFile;

/** Google Drive behind {@link FileGateway}. */
@Component
public class DriveFileGateway implements FileGateway {

    private static final String FILES = "https://www.googleapis.com/drive/v3/files";
    private static final String UPLOAD = "https://www.googleapis.com/upload/drive/v3/files";
    private static final String FIELDS = "id,name,mimeType,size,webViewLink,modifiedTime";

    private final GoogleRequestFactory requestFactory;

    public DriveFileGateway(GoogleRequestFactory requestFactory) {
        this.requestFactory = requestFactory;
    }

    @Override
    public List<StoredFile> list(Integer appUserId, String query, int limit) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.DRIVE_FILE));
        try {
            GenericUrl url = new GenericUrl(FILES);
            url.put("pageSize", Math.min(Math.max(limit, 1), 100));
            url.put("fields", "files(" + FIELDS + ")");
            url.put("orderBy", "modifiedTime desc");
            if (query != null && !query.isBlank()) {
                // Drive wants a query language, not a bare word.
                url.put("q", "name contains '" + query.replace("'", "\\'") + "' and trashed = false");
            } else {
                url.put("q", "trashed = false");
            }

            JsonArray files = GoogleJson.parse(http.buildGetRequest(url).execute()).getAsJsonArray("files");
            if (files == null) {
                return List.of();
            }
            List<StoredFile> result = new ArrayList<>();
            for (JsonElement element : files) {
                result.add(toStoredFile(element.getAsJsonObject()));
            }
            return result;
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    @Override
    public StoredFile upload(Integer appUserId, String name, String contentType, byte[] content) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.DRIVE_FILE));
        try {
            // Drive's multipart upload: a JSON metadata part, then the bytes,
            // joined by a boundary we pick ourselves.
            String boundary = "flexora" + System.nanoTime();
            JsonObject metadata = new JsonObject();
            metadata.addProperty("name", name);

            ByteArrayOutputStream body = new ByteArrayOutputStream();
            body.write(("--" + boundary + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            body.write(metadata.toString().getBytes(StandardCharsets.UTF_8));
            body.write(("\r\n--" + boundary + "\r\nContent-Type: "
                    + (contentType == null ? "application/octet-stream" : contentType) + "\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            body.write(content);
            body.write(("\r\n--" + boundary + "--").getBytes(StandardCharsets.UTF_8));

            GenericUrl url = new GenericUrl(UPLOAD);
            url.put("uploadType", "multipart");
            url.put("fields", FIELDS);

            JsonObject created = GoogleJson.parse(http.buildPostRequest(url,
                    new ByteArrayContent("multipart/related; boundary=" + boundary, body.toByteArray()))
                    .execute());
            return toStoredFile(created);
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    @Override
    public byte[] download(Integer appUserId, String fileId) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.DRIVE_FILE));
        try {
            GenericUrl url = new GenericUrl(FILES + "/" + fileId);
            url.put("alt", "media");
            HttpResponse response = http.buildGetRequest(url).execute();
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                response.getContent().transferTo(out);
                return out.toByteArray();
            } finally {
                response.disconnect();
            }
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    @Override
    public void delete(Integer appUserId, String fileId) {
        HttpRequestFactory http = requestFactory.authorizedFor(appUserId, EnumSet.of(GoogleScope.DRIVE_FILE));
        try {
            http.buildDeleteRequest(new GenericUrl(FILES + "/" + fileId)).execute().disconnect();
        } catch (IOException e) {
            throw gatewayError(e);
        }
    }

    private StoredFile toStoredFile(JsonObject file) {
        Instant modified = null;
        String raw = GoogleJson.string(file, "modifiedTime");
        if (raw != null) {
            try {
                modified = Instant.parse(raw);
            } catch (DateTimeParseException ignored) {
                // Drive has returned a shape we do not know; the rest is still useful.
            }
        }
        return new StoredFile(
                GoogleJson.string(file, "id"),
                GoogleJson.string(file, "name"),
                GoogleJson.string(file, "mimeType"),
                GoogleJson.number(file, "size"),
                GoogleJson.string(file, "webViewLink"),
                modified);
    }

    private ResponseStatusException gatewayError(IOException e) {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Drive request failed: " + e.getMessage(), e);
    }
}
