package com.flexora.backend.integration.web;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.integration.spi.FileGateway;
import com.flexora.backend.integration.spi.model.StoredFile;
import com.flexora.backend.repository.AppUserRepository;

/** Depends on {@link FileGateway}; Drive is just the implementation behind it. */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileGateway fileGateway;
    private final AppUserRepository appUserRepository;

    public FileController(FileGateway fileGateway, AppUserRepository appUserRepository) {
        this.fileGateway = fileGateway;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    public List<StoredFile> list(Authentication authentication,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(defaultValue = "50") int limit) {
        return fileGateway.list(userId(authentication), q, limit);
    }

    @PostMapping
    public StoredFile upload(Authentication authentication, @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file is empty");
        }
        try {
            return fileGateway.upload(userId(authentication),
                    file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read the uploaded file", e);
        }
    }

    @GetMapping("/{fileId}/content")
    public ResponseEntity<byte[]> download(Authentication authentication, @PathVariable String fileId) {
        byte[] content = fileGateway.download(userId(authentication), fileId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileId).build().toString())
                .body(content);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable String fileId) {
        fileGateway.delete(userId(authentication), fileId);
        return ResponseEntity.noContent().build();
    }

    private Integer userId(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return appUserRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .getId();
    }
}
