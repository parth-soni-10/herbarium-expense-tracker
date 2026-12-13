# Contributing to Herbarium

Small guide to build, test and ship the app.

## The project in one minute

- Kotlin and Jetpack Compose. `minSdk 24`, `targetSdk 36`.
- Manual dependency injection: one `AppContainer`, created in `HerbariumApp`.
- Room database (version 3) with migrations; Preferences DataStore for settings.
- No new library without a clear reason. The app is about 2.3 MB and should stay small.
- UI text is short, plain English. Keep the warm apothecary tone, but never unclear.

## Build

You need JDK 17 and Android SDK 36.

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. It installs as
`com.herbarium.app.debug`, next to a release build.

Release builds need `keystore.properties` and the key file (see below):

```bash
./gradlew :app:assembleRelease :app:bundleRelease
```

The bundle for Google Play is `app/build/outputs/bundle/release/app-release.aab`.

## Test

```bash
./gradlew :app:testDebugUnitTest        # JVM unit tests
./gradlew :app:connectedDebugAndroidTest # device or emulator tests
```

Room migration tests and the backup round-trip test run on a device. Add an
instrumented test when you change the schema or the backup format.

## How a change ships

1. Make a branch. Use a short name: `fix/update-dialog`, `feat/weekly-summary`.
2. Keep the pull request small. One topic per PR.
3. CI (`.github/workflows/android.yml`) builds the debug APK, the release APK,
   the AAB and runs the unit tests. Every PR runs it.
4. Merge to `develop` to get a **preview** build. CI publishes it to the
   `preview-latest` release. Use it on your own phone first.
5. Merge to `main` to ship. CI publishes the `herbarium-stable.apk`,
   `herbarium-stable.aab` and `version.json` to the `stable-latest` release.
   This is the build users get.
6. Raise `versionCode` in `app/build.gradle.kts` for every build that ships.
   Raise `versionName` for a feature release.

The app only reads `stable-latest`. A preview build installs as
`com.herbarium.app.preview` and does not look for stable updates.

## The release key

- The key is `keystore/herbarium-release.jks`. Its passwords are in
  `keystore.properties`. Both are gitignored. Never commit them, paste them in
  an issue or put them in a screenshot.
- CI reads four secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS` and
  `KEY_PASSWORD`.
- A build with a different key **cannot install over** the app people already
  have. A push to `main` without the key fails on purpose.
- Keep a backup of the key and the passwords in a password manager, plus one
  offline copy. If the key is lost, the app must get a new application id.
- If you give the key to Google Play, use Play App Signing so Play holds the
  app signing key.

## Release notes

- `CHANGELOG.md` is for the repository: full notes for each version.
- `release-notes.txt` is for users: two or three short lines. CI copies it into
  `version.json`, and the update panel shows it before an update.

## Before you open a pull request

- The debug build compiles.
- `./gradlew :app:lintDebug` is clean. CI runs it on every push and pull request
  and fails the job on an error.
- Unit tests pass. CI runs them on every push and pull request.
- Device tests pass if you changed the database. CI runs all of them on an
  emulator after a push to `main`, so a pull request stays quick.
- New schema? Add a migration and a migration test.
- New UI text? Plain English, short sentences, no jargon.
- New dependency? Say why in the PR. Check the licence first.
- UI change? Take a screenshot and put it in the PR.
- No secret, no token, no `keystore.properties` in the diff.
