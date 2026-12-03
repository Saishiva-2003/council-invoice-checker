# Council Invoice Checker: Saishiva Sangu

A web tool that lets a council accounts clerk upload a supplier invoice (PDF, scan or photo), see what
AI extracted from it next to the original document, and know at a glance whether it is **ready to
approve**, **needs a look**, or is **blocked**.

| | |
|---|---|
| **Stack** | Java 21 · Spring Boot 4.2 · Spring AI 2.1 (Google Gemini) · MySQL 8 + Flyway · React 19 + TypeScript (Vite) |
| **Repo layout** | `backend/` Spring Boot API · `frontend/` React app · `docs/` notes, test invoices, verification log |
| **Live link** | Not deployed; see the demo video below |
| **Key documents** | [Questions & Assumptions](docs/QUESTIONS_AND_ASSUMPTIONS.md) · [Verification log](docs/VERIFICATION_LOG.md) · [Test invoices](docs/test-invoices/) |

---

## The problem, in my words

The accounts team receives hundreds of supplier invoices a week and retypes each one into the payment
system. Retyping is slow, it introduces errors, and last month the same invoice was paid twice.

Using AI to read invoices removes the retyping, but it creates a new risk: an AI model can misread a
blurry scan or produce a value that is not on the page, and it does so confidently. A tool that simply
fills in a form with AI output moves the error from the clerk's keyboard into the AI.

So I framed the problem as **trust, not extraction**:

1. **Read** the invoice automatically, so nobody retypes it.
2. **Verify** the result with rules that do not depend on the AI: does the arithmetic add up, are the
   dates sensible, is this really an invoice, does each value actually appear in the document, and
   has this invoice or this exact file been seen before.
3. **Decide visibly:** show the clerk one clear verdict, the original document beside the data, and
   the reason for every problem next to the field it affects.
4. **Record** who changed or approved what, when, and why.

The double payment drives one non-negotiable requirement: **duplicates are a hard block, and the check
runs again at the moment of approval**, not just at upload.

## Questions I asked (and the answers), and questions I'd still ask

I did not have access to the council during this challenge, so **none of these questions has been
answered**. I wrote them down before building, made an explicit assumption for each one, and built the
assumption in a way that can be changed (a setting or a single rule class) when the real answer
arrives. The full list of 16 questions, with the reasoning behind each, is in
[docs/QUESTIONS_AND_ASSUMPTIONS.md](docs/QUESTIONS_AND_ASSUMPTIONS.md).

| # | Question for the council | Why it matters | What I assumed |
|---|---|---|---|
| 1 | How exactly was last month's invoice paid twice? (same file again, re-sent copy with a new number, paper and PDF copies?) | Each case needs a different check | All three: same file and same supplier + invoice number **block**; same supplier + total within 30 days **warns** |
| 2 | May invoices be sent to a third-party AI service? Is UK/EU data residency or a DPA required? | Invoices contain bank details and personal data (UK GDPR) | Acceptable for a prototype with **fictional invoices only**; the AI provider sits behind one interface so it can be replaced |
| 3 | Which payment system do approved invoices go into, and in what format? | Defines the tool's output | Unknown, so the tool stops at "approved"; export is future work |
| 4 | Is there a supplier master list (VAT numbers, bank details) and do invoices carry PO numbers? | Enables stronger matching and fraud checks | No master list; suppliers matched by normalised name; PO number extracted but not matched |
| 5 | Is there an approval limit that needs a second approver? | Segregation of duties | Invoices of **£10,000+** are always flagged for a careful check |
| 6 | Do any suppliers write dates month-first (US style)? | 03/04/2026 has two meanings | Dates are read as day/month, but ambiguous dates are **flagged for a human to confirm** |
| 7 | How long must invoices and the audit trail be kept, and who may see them? | Retention and access policy | The audit trail is never deleted; retention policy is future work |
| 8 | What matters more: never missing an error, or not over-flagging good invoices? | Sets how strict the checks are | Never missing an error; when unsure, send it to a human |

## Assumptions I made

- **UK council:** GBP by default, VAT at 20/5/0%, dates read as day/month/year.
- **Volume and documents:** hundreds of invoices a week, mostly 1 to 3 pages; PDF, PNG or JPEG under
  10 MB; at most 20 pages.
- **Duplicates:** the same file (SHA-256 hash) or the same supplier + invoice number is a **hard
  block**. The same supplier + total within 30 days is a **warning**. A rejected copy stops counting;
  a copy the AI failed to read still counts, because it could be typed in later and paid.
- **Approval rules:** approving an invoice with warnings requires a note saying what was checked;
  rejecting always requires a reason; approved and rejected invoices are locked.
- **Supplier errors vs AI errors:** the clerk corrects what the AI misread; an error printed on the
  invoice itself (e.g. a wrong total) should be **rejected** and sent back to the supplier.
- **Users:** clerks are trusted staff. There is no login in this prototype; the clerk enters their name
  once and it is recorded on every action.
- **Safety over convenience:** scanned documents always need a look, because the AI's reading cannot be
  cross-checked against a text layer.
- **AI provider:** Google Gemini free tier, fictional data only. Production would need a paid tier with a
  data processing agreement, or a UK/EU-hosted model.

## What I built and how to run it

### Design: the AI extracts, plain Java decides

```
Upload ─► verify real file type (magic bytes) ─► PDF pages + text (PDFBox) ─► SHA-256 fingerprint
       ─► Gemini reads the document into JSON   (runs outside any DB transaction; it takes seconds)
       ─► save invoice + original file ─► 8 validation rules ─► status ─► audit trail
```

No approval status comes from the AI. The AI returns structured data; eight independent, unit-tested
rules produce issues with a severity. **Any ERROR means Blocked, any WARNING means Needs a look,
otherwise Ready to approve.**

| Rule | What it checks | Severity |
|---|---|---|
| Required fields | Supplier, invoice number, date and total are present | Error (missing currency or line items: warning) |
| Document type | Is it actually an invoice? | Receipt/statement: error. Credit note: warning |
| Arithmetic | qty × price = line total; lines add up; subtotal + VAT = total (1p tolerance) | Total mismatch: error. Line mismatch: warning |
| Dates | In the future, over a year old, due before issue date, ambiguous dd/mm | Error or warning |
| Duplicates | Same file; same supplier + number; same supplier + total within 30 days | Error, error, warning |
| Evidence | Do the invoice number, total and supplier really appear in the PDF text? | Warning; scans always flagged |
| AI uncertainty | Anything the model reported as unclear (handwriting, blur) | Warning |
| High value | Total of £10,000 or more | Warning |

**Engineering decisions I'd point a reviewer to:**

- **Strategy pattern for rules.** Each rule implements `ValidationRule`; Spring injects them as a list.
  Adding a rule means adding one class. If a rule throws, the invoice becomes *Needs a look*: a bug can
  never let an invoice through unchecked.
- **Re-check on approval.** The rules run again inside the approval transaction, because a duplicate
  may have been uploaded since the invoice was first checked.
- **Optimistic locking (`@Version`).** If two clerks edit the same invoice, the second gets a clear
  "changed by someone else" instead of silently overwriting.
- **Failure never loses data.** If Gemini is rate-limited or down, the invoice is still saved as
  *Couldn't read* with a plain-language reason; the clerk can use **Re-run AI** or type the details in.
- **Full audit trail.** Every upload, AI run, field edit (old → new value), check and decision is
  recorded with who and when.
- **Money as `DECIMAL`/`BigDecimal`**, never floating point. Schema changes through **Flyway**
  migrations. Secrets only through **environment variables**. Errors returned as RFC 9457
  **ProblemDetail** JSON.

**The clerk's screen:** the original document on the left; on the right, a plain-language verdict and
every extracted field with an auditor-style mark in the margin (✓ checked, ! look at this, ✕ wrong,
– not found). The reason for each mark is written directly under the field, and the verdict links
straight to the marked fields. Dates are also written out in words ("Fri 3 April 2026"), because
browsers display date inputs in the computer's own format, and day/month confusion is exactly what the
tool exists to catch.

### Run it locally

**Prerequisites:** Java 21, MySQL 8, Node.js 20+, and a Gemini API key from
[Google AI Studio](https://aistudio.google.com).

**1. Create the database** (tables are created by Flyway on first start):
```sql
CREATE DATABASE invoice_checker CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

**2. Set environment variables** (no secrets are stored in the repository):

| Variable | Purpose |
|---|---|
| `DB_USERNAME` | MySQL user (defaults to `root`) |
| `DB_PASSWORD` | MySQL password |
| `GEMINI_API_KEY` | Gemini API key |

**3. Start the backend** (http://localhost:8080):
```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

**4. Start the frontend** (http://localhost:5173; it forwards `/api` to the backend):
```bash
cd frontend
npm install
npm run dev
```

**5. Try it:** open http://localhost:5173, enter your name at the top right, and drop a file from
[`docs/test-invoices/`](docs/test-invoices/).

**Configuration** (`backend/src/main/resources/application.properties`): AI model and retry limits,
validation thresholds (`invoice.validation.*`), upload size, and allowed frontend origins (CORS).

### API

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/invoices` | Upload a file (form-data: `file`, `uploadedBy`) |
| `GET` | `/api/invoices?status=&page=&size=` | List invoices, newest first |
| `GET` | `/api/invoices/{id}` | Extracted data, issues and status |
| `PUT` | `/api/invoices/{id}` | Clerk corrections (all checks re-run) |
| `POST` | `/api/invoices/{id}/reprocess` | Run the AI again on the stored file |
| `POST` | `/api/invoices/{id}/approve` · `/reject` | Decision, with note or reason |
| `GET` | `/api/invoices/{id}/document` | The original document |
| `GET` | `/api/invoices/{id}/audit` | Audit trail |

### Known limits

- **Throughput:** extraction takes several seconds per invoice, and the Gemini free tier allows about
  5 requests a minute and occasionally returns 503. Processing is synchronous, so the clerk waits.
  Failures are handled safely, but this is prototype throughput, not production.
- **Privacy:** on the free tier, submitted content may be used by the provider; only fictional invoices
  were used.
- **No authentication:** the clerk's name is typed, not verified.
- **Evidence check is a text search:** it confirms a value appears in the PDF, not where (34.50 would
  match inside 1234.50).
- **Scans are always flagged**, which adds review work for every scanned invoice.
- **Supplier matching is by name only:** no VAT-number or bank-detail matching without a master list.
- **Ambiguous-date warnings are frequent** for UK dates with a day of 12 or less (see question 6).
- **Document type cannot be edited** by the clerk.
- **Files are stored in MySQL** (`LONGBLOB`): acceptable for a prototype, not for long-term volume.
- **No export** to a payment system.

## How I checked it works

**1. Automated tests** (JUnit 5 + AssertJ, `./mvnw test`). They cover the logic that decides whether
money gets paid, independently of the AI:
- Arithmetic rule: totals that add up, a wrong total (error), wrong line maths (warning), and 1p rounding accepted.
- Date rule with a **fixed clock**: future dates, due before issue date, ambiguous vs unambiguous printed dates.
- Status decision: error means Blocked, warning means Needs a look, none means Ready, and a **crashing rule becomes a warning**.
- AI-output mapping: impossible dates become empty, `£` becomes `GBP`, out-of-range amounts are rejected.
- File-type detection from bytes, and supplier-name normalisation ("ACME Ltd." = "Acme Limited").

**2. Test invoices with known answers.** I created 10 fictional invoices with known correct values
([`docs/test-invoices/`](docs/test-invoices/)), each targeting one risk: a clean control case, a wrong
total, an ambiguous date, a 2-page invoice, a **rotated, blurred scan with handwriting**, a café receipt,
a credit note, a re-sent invoice with a new number, a high-value invoice, and a **phone photo** of an
invoice already uploaded (a different file but the same invoice).

**3. End-to-end runs against the real Gemini API**, first through Postman and then through the React UI.
For each one I compared every extracted field with the known values, and the status and rule codes with
the expected result, side by side with the document.

**4. Verification log:** [docs/VERIFICATION_LOG.md](docs/VERIFICATION_LOG.md) records what the tool got
right, what it got wrong, and what I changed as a result. Highlights:
- The clean invoice: all header fields and line items extracted exactly.
- Uploading the same file again: **blocked** as a duplicate (the double-payment scenario).
- The wrong-total invoice: **blocked**, and the tool also flagged a genuinely ambiguous date (12/11/2026)
  that my own expected-results sheet had missed.
- Testing exposed real operational issues (rate limits, a duplicated warning, vague error messages,
  slow responses), and each led to a specific fix, listed in the log.

## How I used AI tools

I used AI in two separate roles, and I treated them very differently: as a **development assistant**,
where I stayed accountable for every line, and as a **component of the product**, where I designed
the system so its output is never trusted without verification.

### 1. As a development assistant (Claude, Anthropic)

| Area | How I used it | How I verified / what I owned |
|---|---|---|
| **Problem framing** | Discussed the brief, risks and trade-offs before writing code | I chose the core principle, "AI extracts, Java decides", and the duplicate-first priority from the double-payment incident |
| **Architecture** | Compared options (synchronous vs async extraction, rule engine design, storage) | I chose a simple synchronous flow for the prototype, and documented async processing as the production next step |
| **Code drafting** | Generated first drafts file by file: entities, Flyway migration, rules, service, controller, React screens | I created every file myself in Eclipse and VS Code, integrated it into my project structure, ran it, and committed in small, reviewable steps |
| **Tests** | Drafted unit tests for the validation rules and mappers | I ran them locally and kept the cases tied to real risks (rounding, ambiguous dates, a crashing rule) |
| **Test data** | Generated 10 fictional invoices with a script, including a degraded scan and a phone photo | Each has documented correct values, which I used to check the AI's extraction field by field |
| **Debugging** | Shared real stack traces and logs to find root causes | I reproduced every issue, applied the fix, and confirmed it with a re-run |
| **Documentation** | Helped structure the README, questions and verification log | I reviewed every statement against what I actually built and observed |

**Where the AI assistant was wrong, and how I caught it.** This mattered as much as where it helped:
- **Package mismatch:** generated code imported `...entity.*`, but my entities live in `...model`. The
  result was misleading compiler errors ("method undefined"). I traced it to the imports and fixed them
  across the project.
- **Framework version:** the first plan targeted Spring Boot 3; Spring AI 2.x requires Boot 4. I
  corrected it when I set up the project.
- **Configuration that broke production behaviour:** a suggested speed setting (`thinking-budget=0`)
  made the chosen Gemini model reject every request. The audit trail showed repeated failures, I
  isolated the setting, and I removed it.
- **Model names:** the suggested model name was not one my API key could use. I queried the API for the
  models actually available and chose one from that list.
- **Duplicate warnings:** after testing, I noticed the AI prompt and a Java rule reported the same date
  problem. I kept the deterministic Java rule as the single source and removed it from the prompt.

**My working rules for AI-assisted coding:** generate in small units; never commit code I haven't run;
verify against known answers, not against the AI's own explanation; keep secrets out of prompts and out
of the repository; and be able to explain every class without the tool.

### 2. As a product component (Google Gemini via Spring AI)

- **Structured output:** Spring AI's `BeanOutputConverter` turns a Java record into a JSON schema, so
  the model fills a typed contract rather than free text.
- **Constrained prompt:** report only what is printed and use `null` instead of guessing; the supplier
  is the party asking to be paid; UK date order; flag handwriting or blur as warnings.
- **Guardrails around the model:** every value goes through deterministic checks; values not found in
  the PDF text are flagged; scans always go to a human; the raw AI response is stored for audit.
- **Operational resilience:** limited automatic retries (to protect the free-tier quota), clear
  messages for rate limits and outages, and **Re-run AI** without re-uploading.
- **Model choice from evidence:** I measured extraction time per call (it is logged) and moved from
  Flash to **Flash-Lite** with a shorter prompt for speed, and I record the model used on every invoice.

## What I'd do next with more time

1. **Background processing:** return immediately with *Processing* and update the screen when the AI
   finishes (`@Async` or a message queue), so clerks never wait on the AI.
2. **Text-first extraction:** send PDFBox text for digital PDFs and images only for scans. This is
   faster, cheaper, and easier to verify.
3. **Supplier master data:** match on VAT number and flag **changed bank details**, one of the most
   common invoice-fraud patterns.
4. **Segregation of duties:** a second approver above a threshold, plus single sign-on and roles
   (clerk, approver, auditor).
5. **Payment-system export** in the council's import format.
6. **Integration tests with Testcontainers** (real MySQL), and a GitHub Actions pipeline.
7. **Accuracy monitoring:** use clerk corrections to measure which fields the AI gets wrong most often.
8. **Production hosting** with a paid AI tier or a UK/EU-hosted model, file storage outside the
   database, and a retention policy.

## Demo link : https://drive.google.com/file/d/1vtEeMXNrhY2-fm0YB27zcxBpJml2vDPY/view?usp=sharing 
