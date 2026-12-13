package com.spatialaudio.converter.service;

import com.spatialaudio.converter.exception.ApiException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;

/**
 * Files live under holosound.storage-dir/uploads and /outputs, named by job id only - the client's
 * filename is never used as a path (no path-traversal possible).
 */
@Service
public class StorageService {

    private static final Set<String> ALLOWED = Set.of("mp3", "wav", "m4a", "aac", "flac", "ogg", "opus", "wma", "mp4");

    private final Path root;
    private final Path uploads;
    private final Path outputs;

    public StorageService(@Value("${holosound.storage-dir:./holosound-data}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.uploads = root.resolve("uploads");
        this.outputs = root.resolve("outputs");
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(uploads);
        Files.createDirectories(outputs);
    }

    /** Validates the upload and saves it as uploads/{jobId}.{ext}. */
    public Path saveUpload(String jobId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please choose an audio file.");
        }
        String ext = extensionOf(file.getOriginalFilename());
        if (!ALLOWED.contains(ext)) {
            throw ApiException.badRequest("Unsupported file type. Use: mp3, wav, m4a, aac, flac, ogg, opus.");
        }
        Path target = uploads.resolve(jobId + "." + ext);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Could not store upload", e);
        }
        return target;
    }

    public Path outputPath(String jobId, String format) {
        return outputs.resolve(jobId + "." + format);
    }

    /** Only deletes files that are inside our own storage folder. */
    public void deleteQuietly(String path) {
        if (path == null) {
            return;
        }
        try {
            Path p = Path.of(path).toAbsolutePath().normalize();
            if (p.startsWith(root)) {
                Files.deleteIfExists(p);
            }
        } catch (Exception ignored) {
            // best effort
        }
    }

    static String extensionOf(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
