package com.example.media.web;

import com.example.media.domain.MediaAsset;
import com.example.media.security.JwtStaff;
import com.example.media.service.MediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;

    @PostMapping(value = "/api/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file) throws IOException {
        if (!JwtStaff.isAdminOrStaff(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return ResponseEntity.ok(Map.of("data", mediaService.store(file)));
    }

    @GetMapping("/api/media/{id}")
    public ResponseEntity<Resource> download(@PathVariable long id) {
        MediaAsset meta = mediaService.meta(id);
        Resource body = mediaService.load(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + meta.getOriginalName().replace("\"", "") + "\"")
                .contentType(MediaType.parseMediaType(meta.getContentType()))
                .body(body);
    }
}
