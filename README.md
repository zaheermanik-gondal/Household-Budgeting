# Household Budget Manager

Offline-first Android household finance app. English interface, PKR currency, local SQLite storage, no account or cloud sync.

## Build an APK
Push to `main` or run **Actions → Build Household Budget APK → Run workflow**. Download the `HouseholdBudgetManager-debug-apk` artifact from the completed workflow.

## Privacy
The app requests no internet permission. Data is stored in the app's private local SQLite database. Export/restore and encrypted backup are planned for a subsequent release; do not uninstall before exporting important data.

## Current scope
Income and expense transactions, category and account selection, monthly totals, installment cost calculator, and installment records. This is an initial functional release; recurring reminders, richer reports, and backup/restore are planned follow-ups.
