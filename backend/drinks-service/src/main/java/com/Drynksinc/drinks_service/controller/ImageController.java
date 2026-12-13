package com.Drynksinc.drinks_service.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
@RestController
public class ImageController {

    private final Path root;

    public ImageController(@Value("${app.uploads.dir}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    @GetMapping("/images/{file}")
    public ResponseEntity<Resource> get(@PathVariable String file) {
        Path p = root.resolve(file).normalize();
        // path-traversal guard: "../../etc/passwd" must not escape the uploads folder
        if (!p.startsWith(root) || !Files.isRegularFile(p)) {
            return ResponseEntity.notFound().build();
        }
        MediaType type = file.toLowerCase().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)))
                .body(new FileSystemResource(p));
    }
}