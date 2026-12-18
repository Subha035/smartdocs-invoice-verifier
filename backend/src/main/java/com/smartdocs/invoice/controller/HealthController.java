package com.smartdocs.invoice.controller;

import com.smartdocs.invoice.service.GeminiExtractionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final GeminiExtractionService geminiExtractionService;

    public HealthController(GeminiExtractionService geminiExtractionService) {
        this.geminiExtractionService = geminiExtractionService;
    }

    @GetMapping
    public Map<String, Object> health() {
        boolean aiConfigured = geminiExtractionService.isConfigured();
        return Map.of(
                "status", "UP",
                "aiConfigured", aiConfigured,
                "aiMessage", aiConfigured
                        ? "Gemini AI extraction is configured."
                        : "GEMINI_API_KEY is not set. Manual entry is available; AI extraction is disabled."
        );
    }
}
