package com.flexora.backend.service.file;

import com.flexora.backend.entity.File;

import java.util.List;

public interface FileService {
    public List<File> findByLeadId(int leadId);

    public List<File> getContractFiles(int contractId);

    public void save(File file);

    public void delete(File file);
}
