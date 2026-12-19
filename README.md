# The Invoice That Almost Got Paid: Subhadeep Ghosh

> **Live Frontend:** https://smartdocs-invoice-verifier.vercel.app/  
> **Live Backend:** https://smartdocs-invoice-backend.onrender.com/  
> **GitHub Repository:** https://github.com/Subha035/smartdocs-invoice-verifier  
> **Demo Video:** https://drive.google.com/file/d/1EiDSl0c8Lxy7mCjH-sHutUKxNh7RlhPY/view?usp=drive_link

---

## The problem, in my words
City council accounts-payable clerks process hundreds of supplier invoices in mixed formats (digital PDFs, scanned PDFs, and photos). Manually re-keying line items and totals is slow and error-prone, and a single missed arithmetic discrepancy or duplicate invoice can result in an improper payment.

The goal is to give clerks an AI-assisted intake and review workbench that extracts structured fields, **independently** verifies all math and duplicate risks using deterministic Java `BigDecimal` logic, and keeps humans strictly in control of approval.

## Questions I asked (and the answers), and questions I'd still ask
See [QUESTIONS_AND_ASSUMPTIONS.md](./QUESTIONS_AND_ASSUMPTIONS.md) for the full list of council discovery questions covering invoice formats, volumes, currencies, tax rules, ERP integration, privacy/retention, and approval authority.

## Assumptions I made
- **Persistence:** H2 in-memory storage is used for easy local setup, behind standard Spring Data JPA repositories (`InvoiceRepository`, `AuditLogRepository`) so PostgreSQL/MySQL can be swapped in later.
- **AI Configuration:** `GEMINI_API_KEY` is read from the environment; when absent or unavailable, the app starts cleanly and supports manual entry.
- **Human-in-the-loop:** The system never automatically approves or initiates payments. `VERIFIED` means eligible for human review.

## What I built and how to run it

| Layer | Stack |
|---|---|
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, Vitest |
| **Backend** | Java 21, Spring Boot 3.4, Maven Wrapper (`mvnw.cmd`), Apache PDFBox 3.0.3, H2, JUnit 5 |
| **AI Extraction** | Google Gemini REST API (`gemini-2.5-flash`) with multimodal PDF/image support & retry |
| **Hosting** | Vercel (Frontend) + Render Docker (Backend) |

### Run Locally
1. Copy `.env.example` to `.env` and optionally set `GEMINI_API_KEY`.
2. **Backend:**
   ```powershell
   cd backend
   $env:GEMINI_API_KEY="your_key_here"   # optional
   .\mvnw.cmd spring-boot:run
   ```
3. **Frontend:**
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
4. Open `http://localhost:5173`.

## How I checked it works
- **Backend tests:** `cd backend; .\mvnw.cmd test` (unit tests for `BigDecimal` math, tax-inclusive GST/VAT handling, `grossAmount - discount == total`, rounding tolerance, duplicate normalization, file magic-byte validation, and Gemini error/malformed-JSON handling).
- **Frontend tests & build:** `cd frontend; npm test` and `npm run build`.
- **Fixture results:** Documented in [VERIFICATION_LOG.md](./VERIFICATION_LOG.md).

## How I used AI tools
See [AI_USAGE.md](./AI_USAGE.md) for details on how Antigravity and Google Gemini were used, how outputs were verified, and known limitations.

## What I'd do next with more time
- Add PostgreSQL + Flyway migrations for persistent cloud storage.
- Add bounding-box/page-level evidence highlighting in the PDF viewer.
- Integrate with the council's ERP vendor master list for stronger duplicate/fraud checks.

## Demo: https://drive.google.com/file/d/1EiDSl0c8Lxy7mCjH-sHutUKxNh7RlhPY/view?usp=drive_link
