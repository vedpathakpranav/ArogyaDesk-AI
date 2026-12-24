package com.arogyadesk.service;

import com.arogyadesk.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");
    private static final long MAX_FILE_SIZE = 15L * 1024L * 1024L;

    private final Path rootStoragePath;

    public FileStorageService(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootStoragePath = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootStoragePath.resolve("reports"));
            Files.createDirectories(this.rootStoragePath.resolve("pdfs"));
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize private storage directories", e);
        }
    }

    public StoredFileResult storeReportFile(MultipartFile file, String patientCode) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("Uploaded file is empty.", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApiException("File exceeds 15 MB size limit: " + file.getOriginalFilename(), HttpStatus.BAD_REQUEST);
        }

        String originalName = file.getOriginalFilename() != null ? Paths.get(file.getOriginalFilename()).getFileName().toString() : "report";
        String ext = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ApiException("Unsupported file type '" + ext + "'. Allowed formats: PDF, JPG, JPEG, PNG.", HttpStatus.BAD_REQUEST);
        }

        String safeFolder = patientCode.replaceAll("[^a-zA-Z0-9_-]", "_");
        Path patientDir = rootStoragePath.resolve("reports").resolve(safeFolder).normalize();
        if (!patientDir.startsWith(rootStoragePath)) {
            throw new ApiException("Invalid storage path.", HttpStatus.BAD_REQUEST);
        }

        try {
            Files.createDirectories(patientDir);
            String storedFilename = UUID.randomUUID() + "." + ext;
            Path targetPath = patientDir.resolve(storedFilename).normalize();
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            StoredFileResult result = new StoredFileResult();
            result.originalFilename = originalName;
            result.storedFilename = storedFilename;
            result.filePath = targetPath.toString();
            result.fileType = ext.toUpperCase();
            result.fileSize = file.getSize();
            return result;
        } catch (IOException e) {
            throw new ApiException("Failed to store uploaded file safely.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public Path getPdfStorageDirectory() {
        return rootStoragePath.resolve("pdfs").normalize();
    }

    public byte[] readPrivateFileBytes(String storedPath) {
        try {
            Path path = Paths.get(storedPath).toAbsolutePath().normalize();
            if (!path.startsWith(rootStoragePath)) {
                throw new ApiException("Access to file path denied.", HttpStatus.FORBIDDEN);
            }
            if (!Files.exists(path)) {
                throw new ApiException("Stored file not found on server.", HttpStatus.NOT_FOUND);
            }
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new ApiException("Unable to read stored file.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }

    public static class StoredFileResult {
        public String originalFilename;
        public String storedFilename;
        public String filePath;
        public String fileType;
        public long fileSize;
    }
}
