package com.smartdocs.invoice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;

@Service
public class FileValidationService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg");

    private final long maxSizeBytes;

    public FileValidationService(@Value("${smartdocs.upload.max-size-bytes:10485760}") long maxSizeBytes) {
        this.maxSizeBytes = maxSizeBytes;
    }

    public String validateAndDetectMimeType(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new IllegalArgumentException("File exceeds maximum allowed size of " + (maxSizeBytes / (1024 * 1024)) + " MB.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            throw new IllegalArgumentException("File must have a valid extension (.pdf, .png, .jpg, .jpeg).");
        }
        String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Unsupported file extension: ." + ext + ". Allowed: PDF, PNG, JPG.");
        }

        byte[] header = new byte[8];
        try (var is = file.getInputStream()) {
            int read = is.read(header);
            if (read < 4) {
                throw new IllegalArgumentException("File is too small or corrupted.");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read uploaded file.", e);
        }

        String detectedMime = detectMimeFromMagicBytes(header);
        if (detectedMime == null) {
            throw new IllegalArgumentException("File content does not match a valid PDF, PNG or JPEG signature.");
        }

        if ("pdf".equals(ext) && !"application/pdf".equals(detectedMime)) {
            throw new IllegalArgumentException("File extension is .pdf but content is not a valid PDF.");
        }
        if ("png".equals(ext) && !"image/png".equals(detectedMime)) {
            throw new IllegalArgumentException("File extension is .png but content is not a valid PNG.");
        }
        if (("jpg".equals(ext) || "jpeg".equals(ext)) && !"image/jpeg".equals(detectedMime)) {
            throw new IllegalArgumentException("File extension is ." + ext + " but content is not a valid JPEG.");
        }

        return detectedMime;
    }

    private String detectMimeFromMagicBytes(byte[] b) {
        // PDF: %PDF-
        if (b[0] == 0x25 && b[1] == 0x50 && b[2] == 0x44 && b[3] == 0x46) {
            return "application/pdf";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47) {
            return "image/png";
        }
        // JPEG: FF D8 FF
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        return null;
    }
}
