package com.smartdocs.invoice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartdocs.invoice.model.ExtractionStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiExtractionServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void returnsAiUnavailableWhenApiKeyMissing() {
        GeminiExtractionService service = new GeminiExtractionService("", "gemini-2.5-flash", 30, objectMapper);
        var doc = new DocumentProcessingService.ProcessedDocument("Invoice #123", true, "application/pdf", new byte[]{1, 2});
        var outcome = service.extract(doc);
        assertEquals(ExtractionStatus.AI_UNAVAILABLE_MANUAL, outcome.status());
        assertNull(outcome.data());
    }

    @Test
    void returnsOcrNeededWhenApiKeyMissingAndNoEmbeddedText() {
        GeminiExtractionService service = new GeminiExtractionService("", "gemini-2.5-flash", 30, objectMapper);
        var doc = new DocumentProcessingService.ProcessedDocument("", false, "image/png", new byte[]{1, 2});
        var outcome = service.extract(doc);
        assertEquals(ExtractionStatus.OCR_NEEDED, outcome.status());
        assertNull(outcome.data());
    }

    @Test
    void handlesMalformedJsonGracefully() {
        GeminiExtractionService service = new GeminiExtractionService("test-key", "gemini-2.5-flash", 30, objectMapper);
        String badBody = """
                {"candidates":[{"content":{"parts":[{"text":"{not valid json"}]}}]}
                """;
        var outcome = service.parseGeminiResponse(badBody);
        assertEquals(ExtractionStatus.AI_ERROR_MANUAL, outcome.status());
        assertNull(outcome.data());
    }

    @Test
    void parsesValidResponseWithNullFieldsPreserved() {
        GeminiExtractionService service = new GeminiExtractionService("test-key", "gemini-2.5-flash", 30, objectMapper);
        String goodBody = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"vendorName\\":\\"City Water\\",\\"invoiceNumber\\":null,\\"invoiceDate\\":\\"2026-11-01\\",\\"dueDate\\":null,\\"currency\\":\\"USD\\",\\"lineItems\\":[],\\"subtotal\\":100.00,\\"tax\\":10.00,\\"total\\":110.00,\\"paymentReference\\":null}"}]}}]}
                """;
        var outcome = service.parseGeminiResponse(goodBody);
        assertEquals(ExtractionStatus.AI_EXTRACTED, outcome.status());
        assertNotNull(outcome.data());
        assertEquals("City Water", outcome.data().vendorName());
        assertNull(outcome.data().invoiceNumber());
        assertNull(outcome.data().dueDate());
    }
}
