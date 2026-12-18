# Questions and Assumptions — City Council Accounts Payable

## Known Requirements (from Challenge Brief)
- **Supported formats:** PDF, PNG, JPG/JPEG uploads.
- **Core risk:** Invoices with arithmetic errors, missing fields or duplicate submissions must be caught before human approval/payment.
- **AI boundary:** AI (Google Gemini) assists with structured extraction, but **deterministic Java `BigDecimal` logic** performs all arithmetic and duplicate checks.
- **No auto-approval:** The system must never automatically approve or initiate payment. `VERIFIED` means eligible for human review; `RECORDED_AS_PAID` is a local demo-only status.

## Questions I Would Ask the Council
1. **Invoice formats & volume:** What percentage of incoming invoices are native digital PDFs vs. scanned PDFs or mobile photos, and what is the expected daily/monthly volume?
2. **Currencies & tax rules:** Does the council only pay in one local currency or are multi-currency invoices common? Are there mixed tax rates (e.g., GST-free + taxable items on the same invoice) or withholding taxes?
3. **Accuracy & tolerance:** What rounding tolerance is acceptable per currency (currently configured as `0.01` for decimal currencies and `1` for zero-decimal currencies like JPY)?
4. **Duplicate & payment records:** Should duplicate detection check against an external ERP/finance ledger or only records within this system? How should credit notes or partial/milestone invoices with the same PO number be handled?
5. **Privacy & retention:** Are supplier invoices considered sensitive financial/PII records that must not be sent to external cloud AI APIs or is Google Gemini API approved under the council's data-processing agreement? How long must uploaded files and audit logs be retained?
6. **Approval workflow:** Who has authority to move an invoice from `VERIFIED` to `APPROVED` in the downstream ERP, and what audit trail fields (clerk ID, timestamp, reason codes) are legally required?

## Assumptions Made
- **Local persistence:** H2 in-memory database is used for zero-friction local evaluation, with Spring Data JPA repositories structured so PostgreSQL/MySQL can be swapped in via `application.yml`.
- **OCR / Scanned documents:** Native PDFs use Apache PDFBox for embedded text extraction. Scanned PDFs and PNG/JPG images are sent directly to Gemini's multimodal endpoint when `GEMINI_API_KEY` is configured; when unconfigured, the app reports `OCR_NEEDED` and allows manual entry.
- **Demo data:** Two clearly labeled synthetic demo records are seeded on startup so the dashboard is immediately inspectable.
