# HESABO Pro — Product Specification

## Product
HESABO Pro is an offline-first Persian (RTL) ledger and receivables manager for independent shopkeepers, freelancers, and small businesses. It is not a general-purpose accounting suite.

## Primary jobs
1. Create and manage customers.
2. Record credit sales, debts, partial payments, and settlements.
3. Track due dates and overdue balances.
4. Produce a clear customer statement and printable/shareable receipt.
5. See a trustworthy overview of outstanding receivables and cash collected.

## Release principles
- Android-first native application using Kotlin, Jetpack Compose, Material 3.
- Persian RTL interface, Jalali-friendly date presentation, amounts in toman.
- Offline by default; no account, API, analytics, ads, or network permission in the initial release.
- Persist data locally. No fake sample records in production.
- Explicit empty states, validation, destructive-action confirmation, and accessible touch targets.
- Never claim legal/tax accounting compliance.

## Pro scope
- Dashboard: total receivables, overdue, collected, customer count, recent activity.
- Customer directory: search, create, edit, archive/delete with safeguards.
- Customer ledger: dated debit/credit entries, notes, due dates, running balance.
- Payment allocation: partial and full payments, immutable transaction history.
- Reports: date range, customer statement, CSV export; PDF/print can follow after validated implementation.
- Settings: currency display, backup/export, restore with validation, privacy/about.
- Local reminders are optional and must request notification permission only when enabled.

## Data integrity
- Store money as integer toman (Long), never floating point.
- Each ledger entry is immutable after posting; corrections are compensating entries.
- A customer's balance is derived from ledger entries, not maintained as a second mutable source of truth.
- Validate non-negative amounts, required names, and payment not exceeding selected outstanding debt unless explicitly recorded as an advance.
- Database schema migrations are required for future changes.
- Backup exports are versioned and validated before restore.

## UX direction
Premium dark-first interface with deep ink surfaces, restrained teal/amber accents, strong typography, clear number hierarchy, subtle motion, and a light theme option. All key workflows must remain usable on small Android screens.

## Acceptance criteria
- Clean Android build in CI.
- Unit tests for balance calculation, payment allocation, validation, and backup parsing.
- App launches without network access.
- No dead primary actions, placeholder screens, or seeded fake data.
- README documents build, architecture, data/privacy behavior, and known limitations.

## Delivery sequence
1. Foundation, theme, navigation, local persistence, CI.
2. Customer CRUD and ledger with tests.
3. Payment flow and dashboard aggregates.
4. Reports, export/restore, reminders, release hardening.
