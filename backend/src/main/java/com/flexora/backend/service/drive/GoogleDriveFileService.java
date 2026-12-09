package com.flexora.backend.service.drive;

import com.flexora.backend.entity.GoogleDriveFile;

import java.util.List;

public interface GoogleDriveFileService {
    public List<GoogleDriveFile> getAllDriveFileByLeadId(int leadId);

    public List<GoogleDriveFile> getAllDriveFileByContactId(int contractId);

    public void save(GoogleDriveFile googleDriveFile);

    public void delete(int id);
}
