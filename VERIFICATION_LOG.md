# Verification Log

All deterministic backend unit tests were executed via `.\mvnw.cmd test` in `backend/`. Frontend tests and production build were executed via `npm test` and `npm run build` in `frontend/`. Live AI extraction and end-to-end flows were verified on the deployed Vercel + Render stack with `GEMINI_API_KEY` configured.

| Fixture | Scenario | Expected Extraction / Validation | Actual Observed Result | Discrepancies | Verification Method | Status |
|---|---|---|---|---|---|---|
| **A** | Clean invoice with correct arithmetic (`2 × 75.00 = 150.00`, `+ 15.00 tax = 165.00`) | `valid = true`, `discrepancies = []`, `VERIFIED` | `valid = true`, `discrepancies = []`, `VERIFIED` | None | `ArithmeticValidationServiceTest` + Live E2E (`Amazon TBP5-340750`: `243.98 + 3.02 = 247.00`) | **PASS** |
| **B** | Image-only PNG upload without `GEMINI_API_KEY` | `OCR_NEEDED` status with actionable message | `ExtractionStatus.OCR_NEEDED`, message: `"AI extraction is unavailable ... OCR/AI is required"` | None | `GeminiExtractionServiceTest` | **PASS** |
| **C** | Invoice missing `invoiceNumber` and `dueDate` | `fieldStatuses` marks missing fields as `Missing` | `fieldStatusJson` marks missing fields as `Missing` | None | `GeminiExtractionServiceTest` + Live E2E | **PASS** |
| **D** | Inconsistent arithmetic (`grossAmount 501.00 - discount 30.00 = 471.00 != total 479.00`) | `valid = false`, `GROSS_AMOUNT_MISMATCH` / `TOTAL_MISMATCH` | `valid = false`, discrepancy flagged with expected vs observed values | None | `ArithmeticValidationServiceTest` + Live E2E (`S V Electronics LIAAAMH270012765`) | **PASS** |
| **E** | Exact duplicate of existing invoice (same normalized vendor & invoice number) | `exactDuplicate = true`, status `POSSIBLE_DUPLICATE` | `exactDuplicate = true`, status `POSSIBLE_DUPLICATE` | None | `DuplicateDetectionServiceTest` + Live E2E | **PASS** |
| **F** | Near-duplicate (same total & date, different invoice number) | `exactDuplicate = false`, `nearDuplicateWarning = true` | `exactDuplicate = false`, `nearDuplicateWarning = true` | None | `DuplicateDetectionServiceTest` | **PASS** |
