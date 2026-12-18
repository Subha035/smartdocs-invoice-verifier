package com.smartdocs.invoice.controller;

import com.smartdocs.invoice.service.GeminiExtractionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final GeminiExtractionService geminiExtractionService;
    private final String keepAliveUrl;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public HealthController(
            GeminiExtractionService geminiExtractionService,
            @Value("${RENDER_EXTERNAL_URL:}") String renderExternalUrl) {
        this.geminiExtractionService = geminiExtractionService;
        this.keepAliveUrl = renderExternalUrl != null && !renderExternalUrl.isBlank()
                ? renderExternalUrl.replaceAll("/+$", "") + "/api/health"
                : "";
    }

    @Scheduled(fixedRate = 600_000)
    public void keepAlive() {
        if (keepAliveUrl.isEmpty()) {
            return;
        }
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(keepAliveUrl))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            httpClient.send(req, HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {
            // Best-effort keep-alive
        }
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
