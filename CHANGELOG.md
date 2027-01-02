# Changelog

## 1.5.4

- **The Android build compiles again.** Room runtime, `room-ktx`, the Room compiler and
  `room-testing` now all use 2.7.2 with androidx.sqlite 2.5.1. Before, a newer Room runtime
  (2.7.0 or 2.8.5) sat next to the 2.6.1 compiler, and the generated database called
  `mCallbacks` and `mDatabase`, which newer Room marks as removed. Kotlin stays on 2.0.21
  and KSP on 2.0.21-1.0.28. Room 2.8.5 needs a newer Kotlin and KSP, so that bump is held.
- No visible change. Tests: 119 unit tests and 25 device tests, unchanged.

## 1.5.3

- **Home ends on a small scene.** The foot of Home now shows a quiet apothecary shelf: a
  medicine jar, a potted herb, a steaming cup, a paper lantern and a small bottle, drawn in
  code with the theme palette. The footer line stays under it, and the scene is readable in
  light and dark mode.
- Tests: `FooterSceneTest` checks that the scene colours reach 3:1 against the background in
  both themes. 119 unit tests in total.

## 1.5.2

- **The Add entry button stays above the navigation bar.** The Add screen did not apply the
  bottom window inset, so with 3-button navigation the save button sat behind the system bar.
  It now uses the navigation bar and keyboard insets, in portrait and landscape.
- **Scrolling pages clear the floating bottom bar.** Home, Ledger, Rewards and Settings used a
  fixed bottom padding that did not include the system navigation bar. The padding now adds the
  real navigation bar inset.
- **The "Paid with" row reads as scrollable.** It fills its width, keeps end padding so the last
  account is fully visible, and fades at the trailing edge while more accounts are off screen.
- Tests: the floating bar padding has unit tests, and a device test checks that the Add entry
  button sits above the navigation bar. 117 unit tests and 25 device tests in total.

## 1.5.1

- **An empty CSV now shows an error.** An empty file used to report "CSV merged: 0 added,
  0 kept." and look like a success. It now shows the same error as a wrong header and adds
  no rows.
- Tests: a device test imports a real CSV file from Downloads through the picker flow and
  checks the rows and totals. It also covers a BOM with Windows line endings, an empty file
  and a wrong header. 91 unit tests and 24 device tests in total.

## 1.5.0

- **Home and the Medicine jars page show the same budget.** Home scaled the drawer budget
  total to the window length, so Home and the budget page showed two different numbers for
  the same budget. Home now shows the real drawer budget total and uses the same money format
  as the budget page. The daily pacing still uses the window maths for safe-to-spend.
- **Monthly says it is a calendar month.** Home no longer says "A paced window, not a
  calendar month" in Monthly mode. That sentence now belongs only to the paced modes.
- Tests: two device tests check that Home and the Medicine jars page show the same budget
  total and that Monthly does not show the paced sentence. 90 unit tests and 20 device tests
  in total.

## 1.4.9

- **The Money heading keeps its full text.** At a phone width the two top-bar actions
  squeezed the title and subtitle, so they were cut off. The actions now sit under the
  heading on narrow screens. A device test checks that the layout.

## 1.4.8

- **A split payment has one shape.** A split could be written with one leg, or with legs that
  did not add up to the entry total. A `Payment` now holds exactly two legs on two different
  accounts, and its factory refuses anything else, so a half payment cannot be built. The rows
  saved are the same two `expense_splits` rows as before.
- **A failed settings read keeps your settings.** The read fell back to empty preferences, so a
  corrupt file dropped the PIN and put the currency back to INR. The last good settings are kept,
  a PIN is remembered as soon as it is written, and the Settings page says the read failed.
- **A row on a missing account is reported.** An entry, a split leg or a transfer that points at
  an account this ledger does not have was added to no balance without a word. The Money page now
  names those rows, and every other number is unchanged.
- **One place describes a stored column.** Both migrations build their `CREATE TABLE`,
  `ALTER TABLE ADD COLUMN` and `CREATE INDEX` from one description of the columns, instead of
  repeating the names by hand. The JSON backup and the CSV file keep their own names, which
  differ from the column names and were left alone.
- **The shared types moved up.** `domain` no longer imports `data.db` and `data.db` no longer
  imports `domain`, so the two packages stop depending on each other.
- **Smaller files.** `UpdateRepository` moved its download, its signature check and its stored
  preferences out, and the Settings, Money, Rewards and Home screens each moved their cards and
  dialogs into their own file. Code moved; behaviour did not.
- Tests: `PaymentTest`, `SettingsReadTest`, `AccountMathTest` and `ColumnsTest` are new, and the
  device tests still pass after every split. 90 unit tests and 17 device tests in total.

## 1.4.7

- **A write that did nothing says so.** A file picker can return a place that opens no
  file. The backup screen said the backup was written, and a CSV export said it saved a
  file with zero entries. Both now say the file was not written.
- **A failed undo stays in the journal.** A restore that failed was marked done and its
  journal row was deleted. The row stays now, and the undo bar says the action is still
  in the journal, so a second tap can retry.
- **A restore counts the rows it dropped.** A backup row that could not be read entered
  neither "added" nor "kept", so a restore that lost rows looked complete. The merge
  message now names each table and how many of its rows were left out.
- **One sum rule for every total.** The non-income sum in a date range was written six
  times with three end rules. One function now serves the home totals, the budget window
  and a challenge cap, so they cannot differ by one day.
- **One amount rule for both fields.** The keypad and the split amount each had their own
  text rule, and the split amount took any number of decimals. Both use one rule now: two
  decimals at most.
- **No hidden seed keys.** The first-entry-of-day bonus depended on a hidden `log` string,
  and two rows were found by fixed ids. The bonus counts its two named reasons, the Other
  drawer is found by name, and the default account is the first one shown.
- **Less code that only forwards.** Two classes that passed every call straight to the
  database are gone; their callers use the database object directly.
- Tests: `SpendRangeTest` (66 date ranges against the old sum), `SeedKeyTest` (a reordered
  drawer and account), and new cases in `MoneyTest`, `BackupRoundTripTest` and
  `RepositoryFlowTest`. 68 unit tests in total.

## 1.4.6

- **CSV keeps income.** The file had no income column, so an export and a read back turned
  income into spending. The last column is now `income`, written as 1 or 0, and a new
  **Merge a CSV** row reads a file back into the ledger. A file from an older version still
  reads, and a missing income counts as zero.
- **A restore lands in the right account.** A merged backup kept the account id from the file,
  which could point at another account or at an id this phone does not have. The restore now
  writes entries, splits and bills into the account that was in use when it started.
- **A turn no longer worries the form.** A device test now turns the phone while an amount is
  half typed on Add, and fails if the amount is lost or the app restarts.
- **One swipe to remove.** The note and drawer rows shared two copies of the same swipe code;
  both now use one helper with the same red tray, the same threshold and the same behaviour.
- Tests: `CsvImporterTest` (an exported file, an older five-column file, a blank income, quoted
  notes, a byte-order mark, bad rows), and a device test for the restore account.

## 1.4.5

- **Back works after a notification.** A notification used to change the app's start screen, so
  the opened screen was the only one in the back stack and Back had nowhere to go. The app now
  opens that screen on top of the current one. Back returns to the screen you were on, and on a
  cold start it returns to Home. This covers the daily reminder and the bill check, and also
  launcher shortcuts and shares.
- **Money in yen is right.** Every amount was stored in cents but printed at a hundredth of the
  value, so typing 500 on the keypad showed 50,000. The keypad, the ledger and the parser now use
  one scale. Short amounts also stop calling a million "1.0k", and the smallest possible amount
  no longer prints as a negative zero.
- **CSV export keeps its columns.** Amounts of 1,000 or more were written with a comma inside an
  unquoted field, so each row gained a column and every later value moved. Amounts are written as
  a plain decimal now.
- **Reset everything leaves nothing behind.** The undo list and the split rows survived a reset,
  so Undo could put a wiped entry back into a clean ledger. Both are cleared with the rest.
- **Forms say why they will not save.** The transfer amount, the balance correction, the opening
  balance, the budget field, a new drawer and a recurring bill took letters and then the confirm
  button did nothing. They take digits and one point only, and each form shows a short error line.
- **Clearing a budget clears it.** An empty budget field used to save the old amount again. An
  empty field now means zero.
- **Accounts match their list.** Archived accounts were counted in the header total while their
  rows were hidden, could be picked for a transfer, and a gift card list where every card was
  archived showed an empty heading. The total, the count, the picker and the empty state all
  follow the rows you can see.
- **Small dead ends removed.** Removing the PIN left its dialog open. Send a test note claimed
  success while Android was blocking notes. A switch that was disabled looked enabled.
- **Entries and bills stay honest.** Editing an entry paid from two accounts dropped the second
  part. Marking a bill paid could write an entry dated in the future. A category-cap quest could
  never be claimed and paid out before its window closed.
- **Quests.** Creating one no longer says "+0 herb points", and removing one asks first.
- **Reach and reading.** A tall dialog or sheet could not scroll, so its buttons were out of
  reach on a small screen, a large font or in landscape. A toast covered the Undo button. Buttons
  no longer cut their labels at a large font size. Two date steppers now have names for TalkBack.
- **No double screen.** After the phone restarted the app, a notification's screen was pushed a
  second time. The launch intent is read once now.
- Tests: `MoneyTest` (grouping, yen scale, short units, the amount filter), `CsvExporterTest`
  (row shape, quoting, zero-decimal currency) and `CustomChallengesTest` (a cap pays only after
  its window closes). 18 new cases, 54 unit tests in total.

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
