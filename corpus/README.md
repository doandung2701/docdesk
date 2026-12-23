# DocDesk corpus

Help pages for DocDesk's RAG steps (from-zero plan, step 1 onward). Copy the `corpus/` folder to the root of your DocDesk project.

## Layout

- `corpus/*.md`: 20 help pages for **Pagewren**, a made-up reading-library app (books, highlights, notes, sync, export, API). Everything about Pagewren is fictional, and its web addresses use the reserved `.example` domain.
- `corpus/postgres/pg-*.md`: 37 pages from the PostgreSQL 19 Documentation, converted to Markdown. License and attribution are in `corpus/postgres/NOTICE.txt`.

## File format

Every page starts like this:

```
# Page title

<!-- category: billing | source: ... | url: ... | updated: 2026-03-15 -->
```

- Line 1 is the title, because the plan's ingestion job takes the title from the first line (`firstLine(text)`). That is why there is no YAML front matter at the top.
- The comment on line 3 holds metadata to parse at ingestion: `category` (for the metadata filter in step 7), `source`, `url`, and `updated` for Pagewren pages or `license` for PostgreSQL pages.
- Category values: `how_to`, `bug_report`, `account`, `billing` for Pagewren (matching the triage labels), and `postgres` for the PostgreSQL pages.
- File names are unique across both folders, because the plan stores only the file name as `source`.
- `README.md` sits outside `corpus/` and the notice is a `.txt` file, so the `*.md` ingestion walk skips both.

## Built-in test material

Some Pagewren pages overlap or disagree on purpose, so retrieval and evals have realistic traps:

- **Pro price:** `billing-faq.md` (older) says $5 a month; `plans-and-pricing.md` and `release-notes-2026.md` say $6 since 1 October 2026, with existing subscribers on $5 until 1 April 2027.
- **API rate limit:** `api-overview.md` (older) says 60 requests a minute; `api-rate-limits.md` and the release notes say 120.
- **Upload size:** `getting-started.md` (older) says 50 MB; `import-books.md`, the plans page and the release notes say 100 MB on Pro and Team.
- **Error codes** (PW-1001 to PW-1099, PW-2001 to PW-2015) are in two troubleshooting pages, for the keyword-search lesson.
- Facts the docs do not cover, such as a phone number or a Windows app, are good "I don't know" questions for the golden set.

`billing-faq.md` is the page the plan's guardrail step uses for the planted injection line; it contains no such line yet.

## Pagewren pages

| File | Title | Category |
|---|---|---|
| api-overview.md | Pagewren API overview | how_to |
| api-rate-limits.md | API rate limits | how_to |
| billing-faq.md | Billing FAQ | billing |
| delete-account.md | Delete your account | account |
| export-highlights.md | Export your highlights | how_to |
| getting-started.md | Getting started with Pagewren | how_to |
| highlights-and-notes.md | Highlights and notes | how_to |
| import-books.md | Import books | how_to |
| integrations.md | Integrations | how_to |
| payment-failed-past-due.md | Payment failed or account past due | billing |
| plans-and-pricing.md | Plans and pricing | billing |
| privacy-and-data-retention.md | Privacy and data retention | account |
| refunds-and-cancellation.md | Refunds and cancellation | billing |
| release-notes-2026.md | Release notes 2026 | how_to |
| reset-password.md | Reset your password | account |
| sync-and-devices.md | Sync, devices and offline reading | how_to |
| team-workspaces.md | Team workspaces | account |
| troubleshooting-import-errors.md | Fix import errors | bug_report |
| troubleshooting-sync.md | Fix sync problems | bug_report |
| two-factor-authentication.md | Two-factor authentication | account |

## PostgreSQL 19 pages

| File | Section |
|---|---|
| postgres/pg-backup-dump.md | 25.1. SQL Dump |
| postgres/pg-backup-file.md | 25.2. File System Level Backup |
| postgres/pg-client-authentication-problems.md | 20.15. Authentication Problems |
| postgres/pg-database-roles.md | 21.1. Database Roles |
| postgres/pg-ddl-default.md | 5.2. Default Values |
| postgres/pg-dml-delete.md | 6.3. Deleting Data |
| postgres/pg-dml-insert.md | 6.1. Inserting Data |
| postgres/pg-dml-returning.md | 6.4. Returning Data from Modified Rows |
| postgres/pg-dml-update.md | 6.2. Updating Data |
| postgres/pg-indexes-examine.md | 11.12. Examining Index Usage |
| postgres/pg-indexes-intro.md | 11.1. Introduction |
| postgres/pg-indexes-multicolumn.md | 11.3. Multicolumn Indexes |
| postgres/pg-indexes-types.md | 11.2. Index Types |
| postgres/pg-indexes-unique.md | 11.6. Unique Indexes |
| postgres/pg-mvcc-intro.md | 13.1. Introduction |
| postgres/pg-populate.md | 14.4. Populating a Database |
| postgres/pg-role-attributes.md | 21.2. Role Attributes |
| postgres/pg-server-shutdown.md | 18.5. Shutting Down the Server |
| postgres/pg-server-start.md | 18.3. Starting the Database Server |
| postgres/pg-transaction-iso.md | 13.2. Transaction Isolation |
| postgres/pg-tutorial-accessdb.md | 1.4. Accessing a Database |
| postgres/pg-tutorial-agg.md | 2.7. Aggregate Functions |
| postgres/pg-tutorial-arch.md | 1.2. Architectural Fundamentals |
| postgres/pg-tutorial-concepts.md | 2.2. Concepts |
| postgres/pg-tutorial-createdb.md | 1.3. Creating a Database |
| postgres/pg-tutorial-delete.md | 2.9. Deletions |
| postgres/pg-tutorial-fk.md | 3.3. Foreign Keys |
| postgres/pg-tutorial-inheritance.md | 3.6. Inheritance |
| postgres/pg-tutorial-join.md | 2.6. Joins Between Tables |
| postgres/pg-tutorial-populate.md | 2.4. Populating a Table With Rows |
| postgres/pg-tutorial-select.md | 2.5. Querying a Table |
| postgres/pg-tutorial-table.md | 2.3. Creating a New Table |
| postgres/pg-tutorial-transactions.md | 3.4. Transactions |
| postgres/pg-tutorial-update.md | 2.8. Updates |
| postgres/pg-tutorial-views.md | 3.2. Views |
| postgres/pg-tutorial-window.md | 3.5. Window Functions |
| postgres/pg-upgrading.md | 18.6. Upgrading a PostgreSQL Cluster |

Fetched from https://www.postgresql.org/docs/19/ on 2026-12-21. Cross-reference links inside the pages were turned into plain text.
