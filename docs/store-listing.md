# Herbarium on Google Play

Checklist, copy and answers for the Play Console. The AAB comes from the
existing CI build.

## Before you upload

- [ ] Raise `versionCode` in `app/build.gradle.kts`. Play refuses a code it has
      already seen.
- [ ] Build with the release key. The AAB from CI is already signed.
- [ ] Keep the keystore and passwords safe. Use Play App Signing.
- [ ] Host `docs/privacy.html` at a public URL. GitHub Pages works: enable Pages
      for the repository and use the `docs/` folder.
- [ ] Decide what to do with the in-app updater (see the warning at the end).

## App name

Herbarium

## Short description (80 characters or fewer)

A cosy expense tracker. Your money in drawers, your ledger on your phone.

(73 characters.)

## Full description

```
Herbarium is a small expense tracker that looks like a quiet apothecary.

Your money lives in drawers and medicine jars. A little mascot called Maomao
keeps you company. You earn herbs, tea sets and lanterns for saving, instead of
a scolding.

WHAT IT DOES
• Log an entry in three taps: pick a drawer, type the amount, tuck it in.
• Or just write a sentence. "lidl groceries 4.47 yesterday" becomes an entry
  with the right amount, drawer, account and date.
• Each drawer has a budget jar, so you can see what is left and what is safe to
  spend today.
• Accounts, gift cards, transfers and recurring bills with reminders.
• Search every entry, a monthly chart, JSON backup and CSV export.
• PIN lock, fingerprint unlock, dark mode and ten currencies.

PRIVATE BY DESIGN
No account, no ads, no analytics, no cloud. Your ledger stays on your phone.
Herbarium talks to GitHub only to check for a new build and to download it when
you ask. Automatic Android backup is off, so nothing leaves the phone unless you
export a file yourself.

Herbarium runs on Android 7.0 and newer. It is about 2.3 MB.
```

## Category and listing details

- Category: Finance.
- Tags: expense tracker, budget, personal finance.
- Contact email: your own address. Do not use a fake one.
- Privacy policy URL: the hosted `privacy.html`.
- App icon: 512 × 512 PNG. Feature graphic: 1024 × 500 PNG.
- Screenshots: at least 2 phone screenshots. `docs/screenshots/` has usable
  images; check that they show the current build.

## Content rating

- Questionnaire category: Utility / Productivity / Finance.
- Violence, sex, drugs, gambling, profanity: none.
- User-generated content, chat, location sharing, personal information sharing:
  none.
- Expected result: Everyone (3+). Confirm the result Play shows.

## Data safety answers

Answer these to match the app and `docs/privacy.html`:

- Does your app collect or share any required user data types? **No.**
- Is all user data encrypted in transit? **Not applicable** — no user data is
  collected or sent.
- Do you provide a way for users to request data deletion? **Yes** — all data is
  on the device; removing the app deletes it. The listing and policy explain
  how to export a backup first.
- Ads: **No.** Analytics: **No.**
- The app makes network requests to GitHub for updates. It sends no ledger data
  and no identifier. This is not data collection under the Data safety rules.

## Release steps

1. Open Play Console → Create app. Name: Herbarium. Default language: English.
2. Complete the store listing with the copy above.
3. Complete Data safety, content rating and the target audience form.
4. Set up Play App Signing. Upload the AAB from CI
   (`app/build/outputs/bundle/release/app-release.aab`, also the
   `herbarium-stable.aab` asset on the `stable-latest` release).
5. Create a closed test with a few people first. Check install, update, PIN and
   fingerprint unlock on a real phone.
6. Promote to production. Play reviews the build, usually within a few days.

## Warning: the in-app updater

Google Play expects apps installed from Play to update through Play. An app that
downloads and installs its own APK can break the Device and Network Abuse
policy. Before the first Play release, pick one:

- **Recommended:** turn off the in-app updater in the Play build and use Play's
  own update flow. Keep the GitHub updater for the APK builds from the release
  page. This needs a small code change (a build flag that hides the update
  panel and skips the check).
- Ship only on GitHub, and do not publish on Play.

Do not publish the current build on Play with the updater switched on without
checking this first.
