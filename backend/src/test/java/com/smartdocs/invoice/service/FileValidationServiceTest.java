package com.smartdocs.invoice.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;

class FileValidationServiceTest {

    private final FileValidationService service = new FileValidationService(10 * 1024 * 1024);

    @Test
    void acceptsValidPdfSignature() {
        byte[] pdfBytes = "%PDF-1.4\n%test".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", pdfBytes);
        assertEquals("application/pdf", service.validateAndDetectMimeType(file));
    }

    @Test
    void rejectsSpoofedExtension() {
        byte[] fakePdf = "NOT_A_PDF_FILE".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", fakePdf);
        assertThrows(IllegalArgumentException.class, () -> service.validateAndDetectMimeType(file));
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> service.validateAndDetectMimeType(file));
    }
}
