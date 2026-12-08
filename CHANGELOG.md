# Changelog

## 1.2.1

- **Critical upgrade fix:** a v1 → v2 migration seeded accounts with v3-only columns, so
  upgrading straight from 1.0.0 to 1.2.0 could fail. The seed now uses the v2 column list and
  v2 → v3 adds the decorations afterwards.
- Added Room migration tests for `v1 → v3` and `v2 → v3`, including seeded data and schema
  validation.
- Added a backup round-trip test and made merge counts report unlocks/claims as skipped when
  they already exist.
- The daily reminder now uses `AlarmManager` (`setExactAndAllowWhileIdle` when permitted,
  inexact fallback otherwise) instead of an inexact WorkManager period, and re-arms after boot,
  clock changes and app updates.
- Added an exact-alarm permission row and a re-arm action in Settings.
- Added content descriptions and 48dp touch targets for icon-only actions, the notification
  bell, charts and the back button.
- GitHub Actions moved to current major action tags; added a device smoke test and repository
  flow tests.

## 1.2.0

- Natural-language Scribble entry, share-to-app and launcher shortcuts.
- Safe-to-spend today and monthly/weekly/fortnightly/pay-cycle budget windows.
- Persistent undo for edits, deletes, bill payments and skips.
- Custom and archived accounts, split payments, income entries and 30-day balance projection.
- Versioned JSON backup export and merge import.
- History account/type filters and running ledger balance.
- Recurring suggestions from repeated note + drawer pairs.
- Mascot name, voice and outfit customization; pinned quick-log drawers.
- Custom challenges, notification inbox and daily reminders.

## 1.1.0

- Accounts, gift cards, transfers and recurring payments.
- Bill reminders, CSV export, PIN lock, themes, sample data and reset.
