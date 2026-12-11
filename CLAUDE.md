# Calore: instructions for every session

Read this whole file before you start. It applies to local and cloud sessions.

## How to talk to the owner

- The owner holds the copyright (the company Monoreel) and is not a native English speaker.
  Always write in plain, simple English: short sentences, no jargon. Explain any technical word you must use.
- The owner does not review code line by line and trusts you, so be careful and honest.
  If a test fails, say so. If you skipped something, say so. Never pretend something works.
- At the end of each piece of work, give a short report with these parts:
  what the owner gets as a user, what you did, how you tested it, decisions you made,
  what you need from the owner, and what is not finished.

## Standing rules (never break these)

The full rules are in [docs/implementation/README.md](docs/implementation/README.md) ("Ground rules"). The most important:

1. Everything that works today keeps working.
2. Pure logic goes in `domain/` (no Android imports), with unit tests in `app/src/test`.
3. Every test case in [docs/implementation/algorithms.md](docs/implementation/algorithms.md) must pass exactly as written.
4. Every text a user sees is in English and Czech (`res/values` and `res/values-cs`). Counts use `<plurals>` (Czech needs `one`, `few`, `many`, `other`).
5. A database change means: version bump + migration + migration test + schema JSON committed under `app/schemas/`.
6. Only the dependencies named in the milestone files. Never analytics, ads, Firebase, ML Kit or any other closed-source SDK.
7. Only the network connections listed in [docs/DATA_SOURCES.md](docs/DATA_SOURCES.md).
8. Private data (diary, body, weight, cycle, supplements) never leaves the phone, except as [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md) describes.
9. Unfinished features stay hidden in release builds behind `FeatureFlags.kt`.
10. Never skip, disable or weaken a test. Never change a test case from `algorithms.md` to match the code.
11. Never invent the owner's data: shop products and prices, the Czech food database, server hosting or the data controller, legal texts. If something needs the owner's input, build what you can and ask.
12. The research server address (`calore.researchServerUrl`) stays empty until the owner says so.
13. If a choice changes what users see or what data leaves the phone, stop and ask the owner. Otherwise choose the simplest option and list it under "Decisions I made".
14. Never put a signing key, password or other secret in the repository.

## How we work

- Before each task, read `README.md`, `CONTRIBUTING.md`, [docs/PLAN.md](docs/PLAN.md), [docs/implementation/README.md](docs/implementation/README.md)
  and the milestone, `algorithms.md` and `data-model.md` parts that the task touches.
- Run the full check before every commit (on Windows use `gradlew.bat`):

  ```
  ./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
  ```

  Lint must show 0 errors. The "newer version available" warnings and `OldTargetApi` are known and left alone.
  With a phone or emulator connected, also run `./gradlew connectedDebugAndroidTest`.
- `connectedDebugAndroidTest` uninstalls the app at the end, which deletes the app's data on that phone.
  Before running it on the owner's phone, check whether Calore is installed (`adb shell pm list packages com.calore`).
  If it is, ask the owner first.
- The UI tests need the screen on and unlocked. The owner's phone has a lock; ask the owner to unlock it, never get around it.
  With a phone and an emulator both connected, choose one with the `ANDROID_SERIAL` environment variable.
- Unit tests run on the computer, not on a phone. On Windows, a unit test that writes a DataStore file twice must use
  `OkioStorage` (see `AppPrefsTest`): DataStore's plain file storage cannot replace a file on Windows in unit tests.
- Build needs JDK 17 or newer and the Android SDK with platform 37 and build-tools 37.0.0.
  If the SDK is not found, create `local.properties` with `sdk.dir=<path to the SDK>`. This file is ignored by git; never commit it.
- Commit per task, with a clear message.
- Tick the task's checkbox in its milestone file. Keep the docs true: `PLAN.md`, `DATA_SOURCES.md`, `PRIVACY_POLICY.md`
  and the status line in the implementation README.
- For each release, bump the app version in `app/build.gradle.kts` (`versionCode` and `versionName`).
- Work on a new branch per piece of work, push it, and open a draft pull request with `gh`. Sections:
  What users get / Tasks done / How tested / Decisions I made / Waiting for the owner / Not finished.
- Never push straight to `main`, never force-push, never rewrite pushed history.
- Don't put AI model names in commits, pull requests, code or docs.
- For big data jobs (for example writing many recipes or checking product matches) you may use helper agents,
  but always check their results with scripts and tests, as `tools/` does.

## Project state

Last updated: 11 December 2026.

- **What Calore is:** an Android calorie tracker and meal-prep planner for Czechia. Kotlin, Jetpack Compose, Room, DataStore,
  manual dependency injection in `AppContainer.kt`. Czech and English. No account, no paid servers.
- **Version:** 0.14.0 (versionCode 14). Milestones M0 to M11 are built; see the status table in
  [docs/implementation/README.md](docs/implementation/README.md).
- **Versions to know:** database version 12, backup format 11.
- **Switched off:** research (M10) is built but hidden until the owner gives a server address.
  The household over home Wi-Fi (M11) shows only in debug builds until it is tested on real phones (M11.0).
- **Bundled data:** about 1,000 recipes (`assets/recipes/starter-cz.json`, exactly 30, and `assets/recipes/pack-cz.json`)
  and 262 shop own-brand products without prices (`assets/seed/cz/store-products.json`), made with the scripts in `tools/`.
  They are imported "unrecorded" (`SyncStore.unrecorded`), so they are never sent to the household.
- **Licence:** proprietary, all rights reserved, holder Monoreel (`LICENSE`). Versions before 16 November 2026 were 0BSD.
- **Instrumented tests:** first full run on 11 December 2026 (110 tests). On the owner's Galaxy S21 Ultra (Android 15)
  10 failed; after the fixes in that branch all 110 pass on an Android 15 emulator.

## Waiting for the owner (don't invent these)

1. Shop product research with prices (input #1), optional.
2. Permission to use the Czech food database NutriDatabaze.cz (input #2), optional.
3. Hosting and the data controller for the research server (input #3).
4. A lawyer's review of the licence and the privacy policy, and the Czech translation of the policy (input #4).
5. A Czech wording check of the new recipes.
6. Testing on real phones, including the household with 2 phones and the hub's battery use over a day
   ([decision record 0001](docs/implementation/decisions/0001-household-hub.md), M11.0).
7. A decision on how to sell the app. A Google Play subscription needs the Play Billing library, which is closed-source
   and breaks rule 6. A one-time paid app needs no extra library. Ask the owner before building anything for payments.
8. Release: the owner's signing key (see [docs/RELEASING.md](docs/RELEASING.md); the key stays only with the owner),
   a Google Play account, a store page, and a public page for the privacy policy.
9. Making the GitHub repository private (Settings, General, Danger Zone).
