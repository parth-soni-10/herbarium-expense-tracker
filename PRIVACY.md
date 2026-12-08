# Herbarium privacy

Herbarium is an offline expense tracker.

- The app has **no network permission**. It cannot upload anything.
- There are no accounts, analytics, ads, tracking SDKs, Firebase or crash reporting.
- Entries, budgets, balances, points and settings live in a local Room database and
  Preferences DataStore on the device.
- CSV and JSON exports only happen when you pick a destination with Android's system file
  picker. Herbarium never chooses a destination itself.
- JSON backup import reads only the file you pick.
- Android's standard device backup can include app data if the operating system is configured
  to back it up. That backup is controlled by Android and your device account, not by
  Herbarium. You can disable it in system settings or exclude Herbarium from backup.
- Notifications are generated locally by the app. Notification content stays on the device.
- Removing the app removes its local database and settings. Export a JSON backup first if you
  want to keep the ledger.

Last updated: 8 December 2026.
