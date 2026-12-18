package com.smartdocs.invoice.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class DocumentProcessingService {

    public record ProcessedDocument(
            String extractedText,
            boolean hasEmbeddedText,
            String mimeType,
            byte[] rawBytes
    ) {}

    public ProcessedDocument process(byte[] bytes, String mimeType) {
        if ("application/pdf".equals(mimeType)) {
            try (PDDocument document = Loader.loadPDF(bytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                String text = stripper.getText(document);
                boolean hasText = text != null && !text.trim().isEmpty();
                return new ProcessedDocument(hasText ? text.trim() : "", hasText, mimeType, bytes);
            } catch (IOException e) {
                throw new IllegalArgumentException("Unable to parse PDF document: " + e.getMessage(), e);
            }
        }
        // PNG or JPEG: image-only, no embedded text
        return new ProcessedDocument("", false, mimeType, bytes);
    }
}
