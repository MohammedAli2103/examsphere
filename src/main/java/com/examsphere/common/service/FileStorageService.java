package com.examsphere.common.service;

import com.examsphere.common.exception.StorageException;
import com.examsphere.common.exception.ValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Safe NIO.2 file storage utility preventing directory traversal and validating extensions.
 */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "pdf", "csv", "txt");

    private final Path rootDirectory;

    public FileStorageService(@Value("${examsphere.storage.root-dir:./data/uploads}") String rootDir) {
        this.rootDirectory = Paths.get(rootDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDirectory);
        } catch (IOException ex) {
            throw new StorageException("Could not initialize storage directory.", ex);
        }
    }

    public String store(MultipartFile file, String subdirectory) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("Uploaded file must not be empty.");
        }
        String originalFilename = file.getOriginalFilename();
        String extension = extractExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new ValidationException("Unsupported file extension: ." + extension);
        }

        Path targetDir = rootDirectory.resolve(subdirectory).normalize();
        if (!targetDir.startsWith(rootDirectory)) {
            throw new StorageException("Invalid target storage path.");
        }

        String storedName = UUID.randomUUID() + "." + extension.toLowerCase();
        Path targetPath = targetDir.resolve(storedName).normalize();
        try {
            Files.createDirectories(targetDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return rootDirectory.relativize(targetPath).toString().replace('\\', '/');
        } catch (IOException ex) {
            throw new StorageException("Failed to store file: " + originalFilename, ex);
        }
    }

    public Path resolveSafePath(String relativePath) {
        Path resolved = rootDirectory.resolve(relativePath).normalize();
        if (!resolved.startsWith(rootDirectory)) {
            throw new StorageException("Invalid file path requested.");
        }
        return resolved;
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            throw new ValidationException("File must have a valid extension.");
        }
        return filename.substring(filename.lastIndexOf('.') + 1).trim();
    }
}
