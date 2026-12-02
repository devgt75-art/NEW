# HESABO Pro

Offline-first Persian customer ledger for Android.

## First milestone
- Native Kotlin + Jetpack Compose, RTL-first dark interface.
- Local SQLite persistence; no network permission or remote service.
- Customer creation/search, debt and payment entries, account balances and transaction history.
- Amounts stored as integer toman (Long).

## Build
Run `gradle :app:assembleDebug` from the repository root. Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy and limitations
Records remain in the app's private local database. Uninstalling or clearing app storage deletes them. Backup/export, restore, Jalali date handling, reminders, customer editing, PDF/CSV reports, schema migration tests and release signing are not yet implemented. This is a development milestone, not a store-ready release. See docs/PRODUCT_SPEC.md.
