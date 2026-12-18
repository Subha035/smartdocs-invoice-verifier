# The Invoice That Almost Got Paid: Subhadeep Ghosh

## The problem, in my words
City council accounts-payable clerks process hundreds of supplier invoices in mixed formats (digital PDFs, scanned PDFs, and photos). Manually re-keying line items and totals is slow and error-prone, and a single missed arithmetic discrepancy or duplicate invoice can result in an improper payment. The goal is to give clerks an AI-assisted intake and review workbench that extracts structured fields, **independently** verifies all math and duplicate risks using deterministic code, and keeps humans strictly in control of approval.

## Questions I asked (and the answers), and questions I'd still ask
See [QUESTIONS_AND_ASSUMPTIONS.md](./QUESTIONS_AND_ASSUMPTIONS.md) for the full list of council discovery questions (formats, volumes, currencies, tax rules, ERP integration, privacy/retention, and approval authority).

## Assumptions I made
- H2 in-memory storage is used for easy local setup, behind standard Spring Data JPA repositories.
- `GEMINI_API_KEY` is read from the environment; when absent, the app starts cleanly, disables AI extraction, and supports manual entry.
- `RECORDED_AS_PAID` is a local demo-only status; no real payment rails are connected.

## What I built and how to run it
- **Backend:** Java 21, Spring Boot 3.4, Maven Wrapper (`mvnw.cmd`), Apache PDFBox 3.0.3, H2, JUnit 5.
- **Frontend:** React 18, TypeScript, Vite, Tailwind CSS, Vitest.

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
- **Backend tests:** `cd backend; .\mvnw.cmd test` (unit tests for `BigDecimal` math, rounding tolerance, duplicate normalization, file magic-byte validation, Gemini error/malformed-JSON handling, plus full REST integration tests).
- **Frontend tests & build:** `cd frontend; npm test` and `npm run build`.
- **Fixture results:** Documented in [VERIFICATION_LOG.md](./VERIFICATION_LOG.md).

## How I used AI tools
See [AI_USAGE.md](./AI_USAGE.md).

## What I'd do next with more time
- Add PostgreSQL + Flyway migrations for persistent storage.
- Add bounding-box/page-level evidence highlighting in the PDF viewer.
- Integrate with the council's ERP vendor master list for stronger duplicate/fraud checks.

## Demo: <link to a 3–5 minute video>
`[PLACEHOLDER: Add link to 3–5 minute walkthrough video once recorded]`
