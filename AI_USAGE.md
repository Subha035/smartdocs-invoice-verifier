# AI Usage Disclosure

## How AI Tools Were Used
- **Assistant:** Antigravity (Google Deepmind agentic coding assistant) was used to scaffold the Spring Boot 3.4 / Java 21 backend, React / TypeScript / Tailwind CSS frontend, JUnit 5 unit and integration tests, Vitest frontend test, and project documentation.
- **Runtime AI:** Google Gemini API (`gemini-2.5-flash` via REST `generateContent`) is integrated in `GeminiExtractionService.java` to extract structured JSON from uploaded PDFs and images.

## How Outputs Were Checked
- Every backend service (`ArithmeticValidationService`, `DuplicateDetectionService`, `FileValidationService`, `GeminiExtractionService`) and the full REST workflow (`InvoiceWorkflowIntegrationTest`) were verified with automated JUnit 5 tests (`.\mvnw.cmd test`).
- The frontend was verified with Vitest (`npm test`) and TypeScript + Vite production build (`npm run build`).
- **Live Gemini API:** Live extraction against the Google Gemini API was **not** executed in this environment because no `GEMINI_API_KEY` was provided; missing-key, malformed-JSON, and multimodal/OCR-needed fallback paths were tested deterministically.

## Known AI Limitations
- LLMs can hallucinate or misread numbers on blurry/low-contrast scans. Therefore, all arithmetic checks are performed deterministically in Java (`BigDecimal`), and the UI displays a clear notice that AI output must be verified against the source document.
- **Reminder:** Attach or share the relevant Antigravity conversation transcript as required by the hiring team.
