package com.example.media.service;

import com.example.media.domain.MediaAsset;
import com.example.media.repo.MediaAssetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MediaService {

    private final MediaAssetRepository repository;

    @Value("${app.media.storage-dir}")
    private String storageDir;

    private Path root() throws IOException {
        Path p = Path.of(storageDir).toAbsolutePath().normalize();
        Files.createDirectories(p);
        return p;
    }

    @Transactional
    public Map<String, Object> store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty file");
        }
        String ct = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.bin";
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) ext = original.substring(dot);
        String storedName = UUID.randomUUID() + ext;
        Path dir = root();
        Path target = dir.resolve(storedName);
        file.transferTo(target.toFile());
        Instant now = Instant.now();
        MediaAsset a = MediaAsset.builder()
                .contentType(ct)
                .originalName(original)
                .storedPath(target.toString())
                .sizeBytes(file.getSize())
                .createdAt(now)
                .build();
        a = repository.save(a);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId().intValue());
        m.put("content_type", a.getContentType());
        m.put("url", "/api/media/" + a.getId());
        return m;
    }

    @Transactional(readOnly = true)
    public Resource load(long id) {
        MediaAsset a = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Path p = Path.of(a.getStoredPath());
        if (!Files.isRegularFile(p)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File missing on disk");
        }
        return new FileSystemResource(p);
    }

    @Transactional(readOnly = true)
    public MediaAsset meta(long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
