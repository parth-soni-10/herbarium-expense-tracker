# Herbarium

A small, local-first, reward-filled expense tracker for Android, themed as a cosy imperial-palace
herb apothecary. Native Kotlin + Jetpack Compose, Room, DataStore. The only network calls are the
GitHub update check and the update download you start.

- **Universal APK: ~1.8 MB** — target was under 8 MB.
- **AAB: ~4.3 MB.**
- **Cold start: 692–730 ms** on the test emulator after profile compilation; the first launch
  after install is ~1.3 s while the runtime verifies the APK.
- **Idle animation: 0% janky frames** at 60 Hz.
- ~1.8 MB is the R8-full-mode, resource-shrunk release build. The debug build is larger.

See [CHANGELOG.md](CHANGELOG.md) for release notes and [PRIVACY.md](PRIVACY.md) for the
privacy policy.

## What is in the app

**Log fast**
- Amount → drawer → save. Quick-log chips on Home preselect a drawer, so a repeat expense is
  three taps and typing.
- Natural-language scribble: "lidl groceries 4.47 revolut yesterday" or "salary 3200 aib" is
  parsed locally into an amount, drawer, account, date and income flag.
- Share text to Herbarium from another app, or use the long-press shortcuts for Scribble,
  New expense, Rewards and Money.
- Custom numeric keypad, date stepper, notes, instant edit and delete.
- Split an expense across two accounts; each account carries its own leg.
- Income entries and paydays, kept out of spending totals but included in account balances.
- Eight default drawers (Food, Transport, Shopping, Bills, Fun, Health, Savings, Other) plus
  any custom drawers you add, with pinned drawers on Home and a persistent undo row after
  edits, deletes, bill payments and skips. A deleted default drawer comes back with one tap;
  its old entries stay where the delete moved them.

**Budgets as medicine jars**
- A monthly budget per drawer, drawn as a jar that fills and drains with a spring.
- Budget window can follow the calendar month, a week, a fortnight or a pay cycle (payday day).
- Safe-to-spend today: the remaining period budget paced across the days left.
- Monthly jar on Home, a dedicated "Medicine jars" screen with sliders and quick amounts.
- Overspending is never shamed. The mascot switches to a gentle, supportive tone.

**Understand**
- Custom Canvas donut chart of the month by drawer.
- Custom Canvas weekly bars and a month sparkline.
- Monthly totals, remaining budget, daily average and days left.
- History with whole-ledger search (note or drawer), drawer, month, account and income/spending
  filters, day totals, a running ledger balance, edit and delete.
- Recurring suggestions: repeated note + drawer pairs become one-tap schedules.

**Rewards**
- Herb points for logging, daily first entries, streaks, quiet days and challenges.
- Streak garden: seven pots that sprout as the streak grows.
- 26 collectibles across herbs, tea sets, hairpins, lanterns and mascot outfits, unlocked by
  points. All drawn as vector/Canvas art — no images.
- 11 achievements and a rotating weekly challenge plus a monthly challenge, with claimable
  rewards and a petal/sparkle celebration.
- Make your own quests: log a number of entries, keep no-spend days, or stay under a category
  cap, weekly or monthly.
- Maomao, the chibi apothecary, reacts to every action with 70 encouraging lines stored in
  `res/values/praise.xml`. Her mood (happy, proud, worried, sleepy) follows the budget, and
  her name, voice tone and unlocked outfit are yours to set.

**Practical**
- Accounts and gift cards, ported from `cents.`: AIB, Revolut, Revolut Savings, Cash, and
  Tesco/Lidl/Aldi gift cards. Balances are earned from the ledger — starts, expenses, top-ups,
  transfers and corrections — never stored overrides. Add your own accounts with an emoji,
  rename them, or archive them without losing history.
- 30-day balance projection from upcoming recurring bills and paydays.
- Gift-card logic: top up from AIB, spend by choosing the card in Add, keep the active four
  digits, and see loaded versus spent.
- Recurring payments: daily, weekly, fortnightly, monthly or yearly schedules with a drawer,
  account, next date, paid/skip/edit/remove. Marking one paid writes a normal expense and
  advances the date. Income schedules raise the balance.
- Bill reminders: a 09:00 check for anything due in the next three days, with an aggregate,
  quiet notification. Toggleable and permission-aware.
- In-app inbox: mascot notes, bill nudges and ledger events gather behind the Home bell, with
  unread badges, mark-all-read, swipe-to-remove and a clear-all action with a confirmation.
- Versioned JSON backup export and merge-import (by preserved IDs, never wiping the ledger).
- CSV export through the system file picker (UTF-8 with a BOM for spreadsheets).
- Currency selector (10 currencies) applied to ledgers and account balances; light mode,
  "night lantern" dark mode, or follow the phone's system setting.
- Optional PIN lock (PBKDF2-hashed, never leaves the device).
- Optional daily reminder in Maomao's voice. AlarmManager fires it at the chosen minute (exact when Android grants the permission, battery-friendly otherwise) and re-arms after reboot or a clock change.
- Optional sample month in Settings for looking around; reset everything from the same place.
- Stable updates from GitHub: the app compares the release version code with the installed
  app's version code on open, writes a Lantern note
  when a new build appears, and offers a one-tap download in Settings → App update. If a week
  passes without installing, the app locks until the update is installed. Downloaded APKs live
  in the app cache and are deleted after a successful install. In-app installs require every
  release to be signed with the same key as the installed app: set `KEYSTORE_BASE64`,
  `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` in the repository secrets. A push to `main`
  without the key fails the build and publishes nothing, so nobody is offered an APK that cannot
  install over the app they already have. An update installs in place: the ledger, budgets,
  points, treasures and settings stay, and the app rejects any download that is not signed with
  its own key.

**Privacy**
- No analytics, ads, Firebase or accounts. Herbarium contacts GitHub only to check for a new
  stable build and to download it when you ask. Everything else is Room + DataStore on the
  device. Herbarium turns Android's automatic backup off, so the ledger stays on the phone
  unless you export a backup yourself; delete any backup an older build made in your phone's
  backup settings. See [PRIVACY.md](PRIVACY.md).

## Tech stack

- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3 as a foundation only.
- compileSdk 36 / targetSdk 36 (Android 16), minSdk 24.
- Room 2.6.1 (KSP, schema v3 with tested 1→2 and 2→3 migrations), Preferences DataStore,
  WorkManager 2.10, Navigation Compose.
- Single activity, `ViewModel` + `StateFlow`, manual dependency injection (`di/AppContainer.kt`).
- Animations: `Animatable`, `updateTransition`, springs, Canvas. No Lottie, no chart library,
  no image-loading library.
- Custom shadcn-style component library in `ui/components/` (Button, Card, Input, Label,
  Textarea, Select, Dialog, Sheet, Tabs, Switch, Checkbox, Badge, Progress, Slider, Toast,
  Tooltip, Separator, Skeleton, Avatar). Tokens live in `ui/theme/`.
- Original vector art: mascot `ui/art/Mascot.kt`, collectibles `ui/art/CollectibleArt.kt`,
  jars `ui/art/Jar.kt`, garden `ui/art/Garden.kt`, charts `ui/charts/Charts.kt`,
  celebration `ui/art/Celebration.kt`.
- Two subsetted OFL fonts: Fredoka SemiBold (68 KB before shrinking) and Nunito Regular (28 KB).
  See `assets-src/fonts/` for the source variable fonts and subsetting notes.

## Project layout

```
app/src/main/java/com/herbarium/app/
  data/db        Room entities, DAOs, database + seed, 1→2 account migration
  data/prefs     DataStore settings, PIN hashing, bill-reminder toggle
  data/repo      expenses/categories, accounts/moves, recurring, rewards, CSV export
  domain         immutable models, aggregation, account maths, rewards catalogue, recurrence
  ui/components  in-house shadcn-style design system
  ui/theme       Apothecary palette, typography, shapes
  ui/screens     home, add, history, budget, accounts, recurring, rewards, settings, lock
  ui/art         Canvas mascot, jars, garden, charts, confetti, collectibles
  ui/nav         bottom bar + NavHost
  ui/vm          screen ViewModels and factories
  work           WorkManager daily nudge + due-bill reminder
baselineprofile/  BaselineProfileGenerator (startup + interaction profile)
macrobenchmark/   cold-start and frame-timing benchmarks
```

## Repository workflow

- **`main` is the stable product.** Every push to `main` runs the Android workflow, builds the
  debug + signed release APK and AAB, and updates the `stable-latest` GitHub Release with
  `herbarium-stable.apk`, `herbarium-stable.aab` and `version.json` (the release version code).
  Bump `versionCode` for each stable release; the app prompts only for a higher code.
- **`develop` is the working branch** (and holds the archived parallel draft in `attic/`).
  Feature work lands there first.
- `main` is protected: pull requests are required, the `build` check must pass, force pushes
  and branch deletion are disabled. Direct pushes, admins included, are blocked.
- Add `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` as repository secrets
  to have CI sign the stable APK with your release key. Without them the release build is signed
  with the debug key and remains installable, but is not Play-uploadable.

## Build

Requirements: JDK 17 or 21, Android SDK platform 36 + build-tools 35.0.0.
No Android Studio is required.

```bash
# debug
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk

# release (signed, minified, resource-shrunk)
./gradlew :app:assembleRelease
# signed APK: app/build/outputs/apk/release/app-release.apk
# bundle:     app/build/outputs/bundle/release/app-release.aab
```

The release build uses `keystore.properties` when present. Copy
`keystore.properties.example` and create your own key:

```bash
keytool -genkeypair -v -keystore keystore/herbarium-release.jks -alias herbarium \
  -keyalg RSA -keysize 2048 -validity 10000
```

Without a keystore the release build falls back to the debug signing config so it still
installs locally. For Play, always use your own release key.

Check the size:

```bash
ls -lh app/build/outputs/apk/release/app-release.apk
# or on Windows
Get-Item app/build/outputs/apk/release/app-release.apk | Select-Object Length
# aapt2 dump badging also prints the package/SDK metadata
```

### CI

`.github/workflows/android.yml` builds the debug + release APK and AAB, reports sizes and uploads
artifacts. It uses these optional repository secrets for release signing:

`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

### Tests

```bash
# JVM parser and budget-window tests
./gradlew :app:testDebugUnitTest

# Device smoke test: home shelf renders, Scribble opens
./gradlew :app:connectedDebugAndroidTest
```

The device test needs one emulator or phone (`adb devices`). It launches the real activity, so
run it against a clean install when a PIN is set. The androidTest suite also covers
`v1→v3`/`v2→v3` migrations, the JSON backup round-trip and split/undo/recurring repository
flows.

## Performance

### What the app does

- Pins the window to the fastest supported display mode at startup
  (`preferredDisplayModeId`, `preferredRefreshRate`) and asks for the max frame rate from the
  window surface while a celebration runs (API 30+, via
  `View.setRequestedFrameRate` — the public surface equivalent of `Surface.setFrameRate`).
  It degrades silently to 60 Hz panels and needs no special permissions.
- Animation progress is read in draw/layer phase (`graphicsLayer`, `drawBehind`, Canvas), not
  composition. Charts, jars, garden, confetti and mascot do not recompose per frame.
- All Room, DataStore warm-up, CSV and aggregation work is off the main thread.
- Lists use stable keys; screen models are `@Immutable`; heavy colours/particles are remembered.
- Debug builds show a Choreographer-backed FPS/jank overlay in the top-left.
- R8 full mode, resource shrinking, strong skipping (Kotlin 2.x default), no vector-drawable
  support library, two subsetted fonts, no bitmap assets.
- WorkManager's startup initializer is removed from the manifest; it initialises only when the
  user enables reminders. The splash is released on the first drawn frame, so Room and DataStore
  warm-up never stretches the launch; the dashboard shows its themed skeleton instead.
- The manifest explicitly drops `ACCESS_NETWORK_STATE` and `FOREGROUND_SERVICE` that WorkManager
  would otherwise merge in. The shipped permissions are notifications, wake lock, boot-received,
  internet (update check and download), request-install-packages (the user's update install) and
  the app's own dynamic-receiver permission.

### Benchmark modules

```bash
# Generate a fresh baseline + startup profile on a connected device/emulator
./gradlew :app:generateReleaseBaselineProfile

# Cold start and frame timing
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest
```

The app also ships the generated baseline + startup profiles (5.2 MB of human-readable rules,
compiled to a 6.8 KB `assets/dexopt/baseline.prof`). Generated profile sources live in
`app/src/release/generated/baselineProfiles/` so CI builds are deterministic; regenerate them
with the task above rather than editing them by hand.

### Build stages

| Stage | Scope | Release APK | Frame result |
|---|---|---|---|
| 1 — MVP | design system, logging, drawers, budgets, streaks, praise | 1.50 MB | idle 0%; 60 Hz Home scroll ≈2.2% janky |
| 2 — rewards | garden, collectibles, achievements, challenges, petals | 1.60 MB | same layout; no new per-frame state |
| 3 — money & bills | AIB/accounts, gift cards, transfers, recurring, reminders | **1.64 MB** | idle 0%; Home scroll 2.16%, Settings 3.15% at 60 Hz |

Device: Pixel 6 AVD, Android 15 (API 35), WHPX, host GTX 1650, 60 Hz only.
Release: **1.64 MB APK / 3.87 MB AAB**; cold start **692 / 730 ms** after AOT;
idle **0 / 127** janky frames; Home scroll **4 / 185** janky (P50 21 ms); Settings scroll
**4 / 127** janky (P50 17 ms).

The 60 Hz emulator is the bottleneck: a trivial Settings scroll is also close to the 16.6 ms
budget, and idle animation is clean. On real 120 Hz hardware the draw work is the same but the
panel deadline is 8.3 ms; the strongest evidence for the target is the macrobenchmark module,
which should be run on a 120 Hz device. `frameOverrunMs` above 0 is a missed 8.3 ms deadline.
The <1% jank goal was **not** reached on this 60 Hz software-emulated environment; it is the one
target that needs a physical 120 Hz device to be measured honestly.

The 60 Hz emulator is the bottleneck: a trivial Settings scroll is also close to the 16.6 ms
budget, and idle animation is clean. On real 120 Hz hardware the draw work is the same but the
panel deadline is 8.3 ms; the strongest evidence for the target is the macrobenchmark module,
which should be run on a 120 Hz device. `frameOverrunMs` above 0 is a missed 8.3 ms deadline.
The <1% jank goal was **not** reached on this 60 Hz software-emulated environment; it is the one
target that needs a physical 120 Hz device to be measured honestly.

## Custom artwork

Everything is drawn from code, so nothing needs re-exporting:

- **Mascot** — `ui/art/Mascot.kt`. Colours and shapes are local `Color` constants and Canvas
  primitives. Change hair, robe, flower and satchel shapes there.
- **Collectibles** — `ui/art/CollectibleArt.kt`, one `DrawScope` function per kind plus tier
  colours. Gallery data is `domain/Rewards.kt`.
- **Icons / launcher** — `res/drawable/ic_launcher_foreground.xml`, `ic_splash.xml`,
  `ic_notification.xml`, `ic_launcher_mono.xml`. Keep them vector.
- **Palette and type** — `ui/theme/ApothecaryColors.kt` and `ui/theme/Theme.kt`.
- **Fonts** — replace `res/font/fredoka.ttf` and `nunito.ttf`. They must stay small; the source
  variable fonts and the `pyftsubset` recipe are in `assets-src/fonts/`.
- **Praise lines** — `res/values/praise.xml` (8 arrays, 70 lines). Add lines freely; the
  selector is deterministic per seed.

Do not add copyrighted artwork. The mascot, jars, lanterns, collectibles, charts and confetti
in this repository are original Canvas drawings created for this project.

## Notes

- **Accounts and gift cards**: balances are derived, not stored. An expense debits its account;
  a transfer moves money between accounts without touching spending; a correction is one
  `ADJUST` move. Gift cards add `loaded`/`spent` totals and an active-card suffix. Existing
  v1 expenses migrate to AIB, exactly as `cents.` treats old untagged rows.
- **Recurring**: schedules are local rows. Paying writes an expense through the same repository
  as manual entry (points, budget and balance all update) and moves `nextEpochDay` past the paid
  date. Bill reminders run daily at 09:00 and only notify when something is due within 3 days.
- The theme is *inspired* by the cosy apothecary mood of "The Apothecary Diaries"; the
  mascot is fan art drawn from scratch in code; no official artwork is used.
- Fonts: Fredoka and Nunito, SIL Open Font License. Sources and subsetting instructions in
  `assets-src/fonts/README.md`; licence texts in `assets-src/fonts/OFL-*.txt`.
- See `LICENSES.md` for third-party notices.
- The `attic/` folder contains an earlier parallel draft of screens/VMs kept for reference. It is
  outside the source set and not shipped.
