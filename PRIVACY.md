# Herbarium privacy

Herbarium is a local-first expense tracker.

- The app uses the internet only to ask the public GitHub releases API whether a new stable
  build exists, and to download that APK when you choose to install it. These requests go to
  `api.github.com` and `github.com`; GitHub can see your IP address, as with any web request.
  No account or token is used.
- No ledger entry, backup, setting or identifier is sent to GitHub or anyone else. The app has
  no analytics, ads, tracking SDKs, Firebase or third-party crash service.
- If the app stops with an error, it saves a short note on the device: the time, the app
  version, the phone model and the error text. The note is never sent. You can read, share or
  delete it in Settings.
- If you use Settings → Suggestions, the app sends the words you typed, the app version, the
  Android version and the phone model to the developer. It goes to a Google Form, or opens a
  pre-filled GitHub issue instead when no form is set or the form does not accept answers.
  This happens only when you tap Send, and no ledger entry is included.
- Entries, budgets, balances, points and settings live in a local Room database and
  Preferences DataStore on the device.
- An update check compares the release's version code with the installed app's version code.
  The first launch that sees a newer version stores the time it first saw it and clears its
  "new build" state after the installed version code is at least the release version code.
- Update checks store the last check time and a flag that the in-app note was written. This
  state lives in a separate Preferences DataStore on the device.
- A downloaded APK is kept in the app's private cache. It is deleted after a successful
  install, and the app also deletes stale cache files on later launches. If you install from
  the GitHub page in a browser instead, that browser download is outside the app's control.
- CSV and JSON exports only happen when you pick a destination with Android's system file
  picker. Herbarium never chooses a destination itself.
- JSON backup import reads only the file you pick.
- Android backup is turned off in the current version, so the app data is not copied to
  Google Drive or to another device by the operating system. An older version of Herbarium
  may have uploaded a backup before this change; you can delete that old copy in your phone's
  backup settings (for example Google Drive → Backups). A new copy leaves the phone only when
  you export a JSON or CSV file with the system file picker.
- Notifications are generated locally by the app. Notification content stays on the device.
- Removing the app removes its local database and settings. Export a JSON backup first if you
  want to keep the ledger.

Last updated: 9 December 2026.
