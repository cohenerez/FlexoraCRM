package com.flexora.backend.service.drive;

import org.springframework.stereotype.Service;
import com.flexora.backend.entity.GoogleDriveFile;
import com.flexora.backend.repository.GoogleDriveFileRepository;

import java.util.List;

@Service
public class GoogleDriveFileServiceImpl implements GoogleDriveFileService {

    private final GoogleDriveFileRepository googleDriveFileRepository;

    public GoogleDriveFileServiceImpl(GoogleDriveFileRepository googleDriveFileRepository) {
        this.googleDriveFileRepository = googleDriveFileRepository;
    }

    @Override
    public List<GoogleDriveFile> getAllDriveFileByLeadId(int leadId) {
        return googleDriveFileRepository.findByLeadLeadId(leadId);
    }

    @Override
    public List<GoogleDriveFile> getAllDriveFileByContactId(int contractId) {
        return googleDriveFileRepository.findByContractContractId(contractId);
    }

    @Override
    public void save(GoogleDriveFile googleDriveFile) {
        googleDriveFileRepository.save(googleDriveFile);
    }

    @Override
    public void delete(int id) {
        if (googleDriveFileRepository.findById(id).isPresent()) {
            googleDriveFileRepository.deleteById(id);
        }
    }
}
