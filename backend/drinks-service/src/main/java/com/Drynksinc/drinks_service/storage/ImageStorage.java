package com.Drynksinc.drinks_service.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.UUID;

@Service
public class ImageStorage {

    private final Path root;

    public ImageStorage(@Value("${app.uploads.dir}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    /** Saves the photo and returns the generated file name. */
    public String save(MultipartFile photo) {
        if (photo == null || photo.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Foto em falta.");
        try {
            String ext;
            try (InputStream in = photo.getInputStream()) {
                ext = detectExtension(in.readNBytes(8));
            }
            String name = "drink_" + UUID.randomUUID() + ext;
            try (InputStream in = photo.getInputStream()) {
                Files.copy(in, root.resolve(name));
            }
            return name;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao guardar a foto.");
        }
    }

    /** Used to roll back if the database insert fails. */
    public void delete(String name) {
        try { Files.deleteIfExists(root.resolve(name)); } catch (IOException ignored) {}
    }

    // Checks the real file header; the client's filename and content-type can lie.
    private String detectExtension(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF)
            return ".jpg";
        if (h.length >= 4 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G')
            return ".png";
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ficheiro inválido ou não suportado.");
    }
}