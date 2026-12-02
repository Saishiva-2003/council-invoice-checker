# Invoice checker: frontend

React + TypeScript (Vite) screens for the council invoice checker. A clerk uploads
supplier invoices, sees what the AI read from each one next to the original document,
and decides what is safe to approve.

## Run it locally

You need **Node.js 20 or newer** (`node -v`) and the Spring Boot backend running on port 8080.

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. In development, Vite forwards every `/api` request to
`http://localhost:8080`, so no CORS setup is needed.

Other commands:

| Command | What it does |
|---|---|
| `npm run build` | Type-checks and builds to `dist/` |
| `npm run preview` | Serves the built `dist/` locally |
| `npm run typecheck` | Type-check only |

## Deployed setup

Set `VITE_API_BASE_URL` to the deployed backend URL at build time (see `.env.example`),
and add the frontend's URL to `app.cors.allowed-origins` in the backend.

## Screens

**Invoices (home):** drop one or many invoices (PDF, scan or photo). They are sent one at a
time, because the AI takes a few seconds per document and the free tier allows only a few
requests per minute. The list can be filtered by status.

**Review:** the original document on the left, and the extracted values on the right. Each
value has a mark in the margin, like an auditor ticking a paper invoice:

| Mark | Meaning |
|---|---|
| ✓ (green) | Checks passed for this value |
| ! (amber) | A warning: compare this value with the document |
| ✕ (red) | An error that blocks approval |
| – (grey) | Not found on the document |

The reason for any mark is written directly under the field. The panel at the top states the
overall result in plain words and links to every marked field.

Corrections are saved with **Save changes**, which runs every check again. **Approve** is only
possible for invoices that are ready or that need a look; approving one that needs a look
requires a note saying what was checked. **Reject** always requires a reason. **History**
shows every upload, AI run, edit and decision with who did it and when.

## Design decisions

- **The document is always beside the data.** The clerk's job is comparison, so the two never
  sit on separate screens.
- **Problems are shown where they are.** Each check's message appears under the field it is
  about, not in a separate list the clerk has to match up.
- **Status colours are only used for status** (green, amber, red), so colour always means
  something.
- **Dates are also written out** ("Fri 3 April 2026"), because browsers show date inputs in
  the computer's own format and 03/04 is exactly the ambiguity the tool is meant to catch.
- **The clerk's name is recorded on every action.** There is no login in this prototype, so
  the name is typed once and remembered in the browser.
- **No UI library.** Plain CSS with a small set of variables keeps the bundle small and every
  style easy to trace.

## Project structure

```
src/
  api/            fetch wrapper, API types and calls (one function per endpoint)
  components/     shared pieces (header, marks, upload panel, invoice table)
    review/       review-screen pieces (field row, line items, dialog, history, document)
  lib/            formatting, status labels, form conversion, clerk name
  pages/          InboxPage (list + upload) and InvoicePage (review)
  styles.css      the whole visual system
```

## Known limits

- No login: the name field is trust-based. Production would use the council's single sign-on.
- The list shows the 50 most recent invoices per filter (no paging controls yet).
- Uploads are processed one at a time in the browser tab; closing the tab stops the queue.
