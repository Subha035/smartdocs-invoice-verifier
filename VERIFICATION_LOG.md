# Verification Log

All deterministic backend tests and REST integration tests were executed via `.\mvnw.cmd test` in `backend/`. Frontend tests and production build were executed via `npm test` and `npm run build` in `frontend/`.

> **Note on Live AI:** `GEMINI_API_KEY` was not set during automated test runs, so live Gemini API extraction was not executed. AI-unavailable, OCR-needed, and malformed-JSON paths were verified deterministically.

| Fixture | Scenario | Expected Extraction / Validation | Actual Observed Result | Discrepancies | Verification Method | Status |
|---|---|---|---|---|---|---|
| **A** | Clean invoice with correct arithmetic (`2 × 75.00 = 150.00`, `+ 15.00 tax = 165.00`) | `valid = true`, `discrepancies = []`, `VERIFIED` | `valid = true`, `discrepancies = []`, `VERIFIED` | None | `InvoiceWorkflowIntegrationTest` + `ArithmeticValidationServiceTest` | **PASS** |
| **B** | Image-only PNG upload without `GEMINI_API_KEY` | `OCR_NEEDED` status with actionable message | `ExtractionStatus.OCR_NEEDED`, message: `"AI extraction is unavailable ... OCR/AI is required"` | Live OCR not tested (no API key) | `InvoiceWorkflowIntegrationTest.fixtureB_imageUploadWithoutApiKeyReturnsOcrNeeded` | **PASS** |
| **C** | Invoice missing `invoiceNumber` and `dueDate` | `fieldStatuses` marks both as `Missing` | `fieldStatusJson` contains `"invoiceNumber":"Missing"` and `"dueDate":"Missing"` | None | `InvoiceWorkflowIntegrationTest` | **PASS** |
| **D** | Inconsistent line-item (`2 × 100 != 220`), subtotal (`200`), and total (`250`) | `valid = false`, 3 discrepancies (`LINE_ITEM_MATH_MISMATCH`, `SUBTOTAL_MISMATCH`, `TOTAL_MISMATCH`) | `valid = false`, 3 discrepancies with expected vs observed values | None | `InvoiceWorkflowIntegrationTest` + `ArithmeticValidationServiceTest` | **PASS** |
| **E** | Exact duplicate of Fixture A (`Northside Office Tech Ltd`, `not 9001`) | `exactDuplicate = true`, status `POSSIBLE_DUPLICATE` | `exactDuplicate = true`, status `POSSIBLE_DUPLICATE` | None | `InvoiceWorkflowIntegrationTest` + `DuplicateDetectionServiceTest` | **PASS** |
| **F** | Near-duplicate (same total `165.00` & date `2026-11-20`, different invoice # `NOT-9002`) | `exactDuplicate = false`, `nearDuplicateWarning = true` | `exactDuplicate = false`, `nearDuplicateWarning = true` | None | `InvoiceWorkflowIntegrationTest` + `DuplicateDetectionServiceTest` | **PASS** |
