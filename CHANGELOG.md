# Changelog

## 1.4.4

- **Back works after a notification.** A notification used to change the app's start screen, so
  the opened screen was the only one in the back stack. Back then had nowhere to go and the app
  stayed put. The app now opens that screen on top of the current one. Back returns to the screen
  you were on, and on a cold start it returns to Home.
- This covers both notifications the app posts: the daily reminder and the bill check.
- Launcher shortcuts and shares use the same path, so Back leaves those screens too.
- Tests: a unit test checks every notification's target screen, and a device test presses Back
  after both notifications, both on a cold start and with the app already open.

## 1.4.3

- **A way out of the lock screen.** If you forget the PIN, `Forgot your PIN?` opens a dialog that
  clears the PIN and the records and opens the app. One shared wipe serves this and Settings →
  Reset everything, so the same things are erased each time.
- The update check no longer says "you are on the newest build" after a failed check. It keeps
  the last error and the last good check time, and both survive a restart.
- Suggestions have a fallback: a Google Form when one is set, a pre-filled GitHub issue when not,
  and GitHub again when the form only takes signed-in people.
- Home reads the expense list once. The weekly digest is part of the Home state instead of a
  second collector in the screen.
- Docs: `GETTING-STARTED.md`, a download badge in the README and a suggestions section in the
  privacy pages.

## 1.4.2

- A "Your week" card on Home: this week's total, entry count, the top drawer and a
  comparison with last week.
- Crash notes stay on the phone. If the app crashes, Settings shows the time, build, device
  and stack trace, and you can share it by hand. Nothing is sent automatically.
- Release notes in the update panel. CI copies the short text from `release-notes.txt` into
  `version.json`, so an update explains itself before you install it.
- A preview channel: every push to `develop` publishes `preview-latest`. The preview APK
  installs beside the stable app and does not look for stable updates.
- CI now runs the unit tests, and the workflow listens to `develop` as well as `main`.
- Docs: `CONTRIBUTING.md`, a Play-ready privacy page and a store listing checklist.

## 1.4.1

- **Fixed the in-app update.** Android hands the install confirmation back to the app, and the
  app did not open it, so the download finished and nothing else happened. The app now opens
  Android's "Do you want to update this app?" screen, finishes the install and deletes the
  downloaded file. Users on 1.4.0 must install this build once from the release page; in-app
  updates work from 1.4.1 onward.

## 1.4.0

- Fingerprint unlock next to the PIN: turn it on in Settings → Security, then a touch opens the
  app. The PIN stays as the fallback, and the row explains what to do when no fingerprint is
  enrolled.
- Set your name in Settings → You. It shows on Home and Maomao says it in her greetings.
- A deleted default drawer comes back with one tap from the budget page; its old entries stay
  where the delete moved them.
- Scribble keeps the drawer you pick when you type the note.
- The mascot is named Maomao everywhere (older text called her Lian).
- Android automatic backup is off. The ledger stays on the phone until you export a JSON or CSV
  file yourself.
- A push to `main` without the release key now fails the build, so nobody is offered an APK that
  cannot install over the app they already have.
- New baseline profile for a faster start.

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
