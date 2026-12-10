package com.flexora.backend.integration.spi;

import java.util.List;

import com.flexora.backend.integration.spi.model.StoredFile;

/** File storage, with no mention of a provider. Google Drive is one implementation. */
public interface FileGateway {

    List<StoredFile> list(Integer appUserId, String query, int limit);

    StoredFile upload(Integer appUserId, String name, String contentType, byte[] content);

    byte[] download(Integer appUserId, String fileId);

    void delete(Integer appUserId, String fileId);
}
