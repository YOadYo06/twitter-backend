package com.youness.twitter.media;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;

@RestController
public class MediaController {

    private static final Map<String, String> ALLOWED = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/gif", ".gif",
            "image/webp", ".webp", "video/mp4", ".mp4");

    record UploadResponse(String url) {}

    private final S3Client s3;
    private final String endpoint;
    private final String bucket;

    MediaController(S3Client s3, @Value("${app.media.endpoint}") String endpoint,
                    @Value("${app.media.bucket}") String bucket) {
        this.s3 = s3;
        this.endpoint = endpoint;
        this.bucket = bucket;
    }

    @PostMapping("/v1/media")
    @ResponseStatus(HttpStatus.CREATED)
    UploadResponse upload(@RequestParam("file") MultipartFile file) throws IOException {
        String type = file.getContentType();
        // This trusts the client's Content-Type. In production, also inspect the file bytes.
        if (type == null || !ALLOWED.containsKey(type)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupported file type");
        }
        String key = UUID.randomUUID() + ALLOWED.get(type);   // never use the user's file name
        try (InputStream in = file.getInputStream()) {
            s3.putObject(p -> p.bucket(bucket).key(key).contentType(type),
                    RequestBody.fromInputStream(in, file.getSize()));
        }
        return new UploadResponse(endpoint + "/" + bucket + "/" + key);
    }
}