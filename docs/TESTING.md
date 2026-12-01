# End-to-end test plan

**Goal:** check that every feature of Calore works the way a person uses it, on the Android versions it supports, in the build people actually install (release), and that updating the app never loses their data.

Written for version 0.14.0 (database version 12). Tick the boxes as you go; write every bug down at once (see [Bugs](#bugs)).

## What is tested already, and the gaps

| Already there | Gap |
| --- | --- |
| 65 JVM unit test files (`app/src/test`): calculator, nutrients, planner, shopping, cycle, sync engine, parsing. CI runs them on every pull request. | They test logic, not screens or the phone. |
| 30 instrumented test files (`app/src/androidTest`): Room, migrations 1→12, repositories, backup round trip, two-database sync, 9 Compose screen tests. | CI only **compiles** them. The milestone docs say no emulator was available, so most have probably never run. |
| Lint and a debug build in CI. | The release APK (R8 shrinking) is built only on a version tag and has no test on a phone. |
| | Never checked by hand (from the milestone docs): upgrading an installed 0.1.0 (M0), the household hub on real phones: Doze, battery, finding the hub on Wi-Fi (M11.0). |
| | No test goes across screens like a person does: set up → log → cook → eat → diary. |

## Phase 0: Set up (half a day)

### Computer

- [ ] Install JDK 17 or newer (Temurin 17, or Android Studio with its bundled JDK) and point `JAVA_HOME` at it.
- [ ] Create `local.properties` with `sdk.dir=<path to your Android SDK>`.
- [ ] `gradlew assembleDebug` builds.

### Phones and emulators

| Device | Needed | Why |
| --- | --- | --- |
| Emulator, API 26 (Android 8.0) | Yes | `minSdk`: the oldest code paths, no notification permission, no per-app language |
| Emulator, API 35 | Yes | The main emulator for instrumented tests |
| One real phone | Yes | Camera (barcodes, QR), fingerprint or face, widget, notifications, Doze |
| Emulator, API 33 | If time | Notification permission prompt and per-app language arrive here |
| Emulator, API 36 | If time | `targetSdk` |
| Emulator, API 37 (Android 17) | Before raising `targetSdk` | `compileSdk`; `build.gradle.kts` says to test here first |
| Second real phone on the same Wi-Fi | For the household | Sync needs two phones |
| Small phone and tablet emulators | If time | Layout |

### Builds

- **Debug APK** (`assembleDebug`): every feature, the household included.
- **Release APK** (`assembleRelease`): what people get; household and research hidden. It comes out unsigned: sign it before installing. Debug and release have the same application id but different keys, so uninstall one before installing the other, and test upgrades debug→debug or release→release.
- **Version 0.1.0** from tag `v1` (`git worktree add ../calore-v1 v1`, then `assembleDebug` there), for the upgrade test. Other versions: `git log --oneline --grep "version 0."`.
- **Research build** (only if testing M10): `-Pcalore.researchServerUrl=<address>` pointing at a test copy of the server with HTTPS (Android blocks plain http). See [`server/README.md`](../server/README.md).

### Test data

- [ ] **A lived-in backup file.** The app uses the phone's clock and has no way to fake time, so the check-in, cycle predictions, stats and supplement history need history that already exists. Use the app for a day, export a backup, then copy the days back in time with a small script so it holds 6 weeks: diary every day, a weight every 2 to 3 days, 3 past periods, supplement ticks, boxes with eat-by dates yesterday, today and tomorrow, a pantry item going off in 2 days, and this week's plan. The weekly check-in needs at least 14 logged days in the last 28 and weights at least 10 days apart.
- [ ] **A big backup file**: 2 years of daily diary and weights, for the speed checks.
- [ ] **Barcodes**: 5 products from Czech shops: one with full data, one with missing nutrients, one with only a per-serving label, one not in Open Food Facts, and one shop own-brand product (Pilos, K-Classic, Clever).
- [ ] **A broken file** for import: a photo renamed to `.json`, an empty file, a backup cut off halfway.

## Phase 1: Run the automated tests (1 day, plus fixes)

- [ ] `gradlew testDebugUnitTest lintDebug assembleDebug` passes (the same as CI).
- [ ] `gradlew -p server test` passes (the research server).
- [ ] `gradlew connectedDebugAndroidTest` on the API 35 emulator. This is probably the first real run, so expect failures. For each one, decide whether the test or the app is wrong, fix it, and note which.
- [ ] The same on the API 26 emulator (migrations, Room and Compose on the oldest Android).
- [ ] Add a CI job that runs the instrumented tests on an emulator (for example `reactivecircus/android-emulator-runner`) so they keep running.

## Phase 2: Journeys a person takes (3 to 5 days)

Each journey goes across screens the way a person uses the app. Run the **P0** journeys on the release APK on the real phone and on the API 26 emulator; the others on one device. Do each journey in English and Czech at least once between them.

### J1 First start and targets (P0)

- [ ] Fresh install: the short setup appears. Fill in body, goal (lose, maintain, gain, recomp) and speed; kg per week and kcal per day appear.
- [ ] Check one case by hand. Mifflin-St Jeor, man, 30 years, 180 cm, 80 kg: BMR 1,780 kcal, then times the activity factor.
- [ ] With a known body fat the calculator uses Katch-McArdle. 80 kg at 20 % fat: BMR 370 + 21.6 × 64 = 1,752 kcal.
- [ ] Macros: automatic from protein per kg; your own split must add up to 100 %.
- [ ] Today shows the targets; Me → Profile shows the same. Change the goal: the targets follow.
- [ ] Odd input: empty, 0, letters, 999 kg, a birth date in the future, under 18. `72,5` in Czech and `72.5` in English.
- [ ] Leave setup halfway, kill the app, open it again: it continues sensibly.

### J2 Logging food (P0)

- [ ] Airplane mode: search a basic food in Czech (`kuřecí prsa`) and English (`chicken breast`). Without accents (`cocka`) finds `Čočka`. Log 150 g to breakfast: the numbers are 1.5 × the per-100 g values.
- [ ] Online: search Open Food Facts; products sold in Czechia come first. Log one with its one-tap serving size.
- [ ] Barcodes: scan a known product; type a code by hand; scan an unknown one, add it, log it. Later, offline, it is still found.
- [ ] Camera permission: deny, so the scanner explains and offers the button to settings; allow there, come back, and the scanner works. Also deny with "don't ask again".
- [ ] Quick add: calories only; calories with macros.
- [ ] Custom food from a label. Edit that food the next day: yesterday's entry does **not** change.
- [ ] Tap an entry, change the grams: totals follow. Remove it, then Undo: it is back.
- [ ] Move between days, jump to a date, log on a past and a future day.
- [ ] One day by hand: calories, protein, carbs, fat, fiber and sugar equal the sum of the entries.
- [ ] Slow network (emulator settings) and Open Food Facts down or timing out: a clear message, no crash, basic foods still found.

### J3 Recipes and dishes (P1)

- [ ] Plan → recipes: about 1,000 recipes load quickly; search in Czech and English.
- [ ] Filter by meal and diet. Set an allergen in the profile: recipes with it disappear until you ask to see them.
- [ ] Scale a recipe for one cook; swap an ingredient; the numbers change by the right amount.
- [ ] Create your own recipe with a custom food in it; per-serving numbers are right; edit it; delete it.
- [ ] Log "1.5 servings" from Add food → Dishes and from the recipe page: the diary shows 1.5 × one serving.
- [ ] Rate 👍 / 👎 on the recipe page.

### J4 Cooking, boxes and eating (P0)

- [ ] Cook two recipes at once: cook mode shows one timeline. Start a timer, lock the screen: it rings on time with exact alarms allowed, and still rings (maybe late) with them denied (the default on Android 14 and newer).
- [ ] Weigh the pot: the empty pot is subtracted. Fill boxes equally, by calories, by person, and mixed from two batches (`130 g chicken + 280 g rice`).
- [ ] Cook the same recipe again: it suggests the cooked weight it learned.
- [ ] Kitchen: boxes in the fridge and freezer with eat-by dates and colours. **Ate it** logs the right numbers to the diary; Undo removes them. Ate part, Freeze (the eat-by date changes), Thawed, Move, Throw away (shows in the waste log and Stats).
- [ ] Today lists the boxes to eat first.
- [ ] Cooking takes ingredients out of the pantry, oldest best-before first.
- [ ] Reminders: "Is the food in the fridge?" 2 hours after cooking; boxes to eat today in the morning; what to thaw at 19:00. Move the phone's clock to just before each.
- [ ] Kill the app in the middle of cook mode and open it again: nothing half-saved, nothing lost.

### J5 Plan, shop, pantry (P0)

- [ ] Profile: diet, allergies, likes and dislikes, budget, cooking days, people I cook for with their own targets.
- [ ] **Plan my week**: each day near the targets, no allergens, within budget. Lock a meal, swap one, regenerate: the locked one stays. Accept.
- [ ] Week plan by hand: prep box, cook fresh, eat out, free; repeat last week; a template.
- [ ] Shopping list = plan minus pantry, in whole packs, grouped by shop. Pick an own-brand product per shop. Add a manual item. Regenerate: manual items and ticks stay.
- [ ] Tick items with the price paid: they are in the pantry. Clear ticked items. Share the list as text into a messenger: readable in both languages.
- [ ] On a cooking day **Cook** fills in recipes and amounts and links each box to its meal. People I cook for get the right grams.
- [ ] Use it up: pantry food going off within 4 days, with recipes that use it.
- [ ] Me → Stats: money spent and thrown away per month matches what you entered; the cheapest protein.

### J6 Body and the weekly check-in (P1)

- [ ] With the lived-in backup: the weight chart has a smooth trend line; gaps don't break it.
- [ ] Body fat with a tape (US Navy) as a man and as a woman; "I know my number"; use it in the calculator. A measurement older than 90 days is no longer used: check what the app says.
- [ ] Check-in with enough history: a new target in small steps; accept and decline. With too little history: it says so and suggests nothing.
- [ ] Check-in and body-fat reminders: switch on, the notification arrives. Android 13 and newer: the permission prompt; deny it and see what the app says.

### J7 Cycle (P1, sensitive data)

- [ ] Off by default: nothing about the cycle shows anywhere until it is switched on.
- [ ] Log periods and how you feel: the next period as a range, today's phase, tips. **Adjust my cycle**: set lengths, fix and add past periods; predictions follow. Czech plurals: 1 den, 2 dny, 5 dní.
- [ ] Plan my week in a period week favours iron-rich meals; the calorie target stays the same.
- [ ] The weight chart shades water-weight days; the check-in leaves them out.
- [ ] App lock: cycle only, then the whole app. Fingerprint, face, PIN, cancel. Leave the app and come back. A phone with no screen lock set up.
- [ ] **With the lock on, open the recent-apps screen: does its preview show cycle data?** The app sets neither `FLAG_SECURE` nor `setRecentsScreenshotEnabled(false)`, so it probably does.
- [ ] Delete cycle data: gone everywhere, and a backup exported afterwards has none.

### J8 Supplements (P1)

- [ ] Add vitamin D and creatine. Today: Taken and Skip. Regularity over 7 and 30 days is right (lived-in backup).
- [ ] Reminders on: the notification arrives on time; Taken and Skip on the notification work with the app closed.
- [ ] Restart the phone: reminders still come. Change the time zone: they come at the new local time. Install a newer build over it: they are kept.
- [ ] Protein powder with calories is counted in the diary.

### J9 Widget (P1)

- [ ] Add "Calore today" to the home screen: calorie ring and protein match Today, the next planned meal, boxes to eat today.
- [ ] **Ate it** on the widget logs the box; the app shows it.
- [ ] Hide-numbers mode on: no numbers on the widget.
- [ ] Over midnight (or the clock set to 23:58) the widget moves to the new day; also after a restart.
- [ ] Resize, dark mode, Czech.

### J10 Settings, backup, language (P0)

- [ ] **Hide-numbers mode**: go screen by screen (Today, diary, Add food, recipes, boxes, plan, shop and its shared text, widget, notifications): no calories or macros anywhere.
- [ ] **Backup**: export on phone A with everything from J1 to J9. Fresh install on phone B (another Android version), import, and compare every area: foods, diary, weights, profile, body, recipes, ratings, boxes, plans, pantry, shops, the shopping list, cycle, supplements.
- [ ] Import on a phone that already has data: it lists what is in the file and asks "Replace your data?". Cancel changes nothing; Replace replaces everything.
- [ ] Known: the export screen says it "Saves your foods, diary and weights", but the file holds much more (recipes, boxes, plans, cycle, supplements …). Fix the text in both languages.
- [ ] Import the broken files: a clear message and nothing changed. A backup from a newer app version: "made by a newer version".
- [ ] Android's own backup: `adb shell bmgr backupnow com.calore.tracker`, uninstall, reinstall: the data comes back.
- [ ] Language: phone in Czech, app in Czech; on Android 13 and newer, set the app to English in Android's settings. Look for English left in Czech screens and long Czech words cut off.
- [ ] Dark theme on every main screen. About, privacy policy and licences open.

### J11 Household (debug build, two phones; P2 until it is released)

- [ ] Phone A creates the household and switches on hub mode: the notification is visible.
- [ ] Phone B joins by scanning the QR code.
- [ ] B finds the hub on an ordinary home router. On a network that keeps devices apart (guest Wi-Fi): a clear message.
- [ ] Shared both ways: shopping list, pantry, boxes, recipes, plans.
- [ ] **Never shared**: log diary, weight, body, cycle and supplements on A; none of it appears on B.
- [ ] Both phones edit the same list offline, then reconnect: the same result on both, nothing lost or doubled.
- [ ] Labels (Mine, don't touch; Shared; Up for grabs), requests (Cook for me, Buy for me, Can I have it?), the activity feed.
- [ ] Remove a member: they stop getting changes and can't connect with the old key.
- [ ] Hub with the screen off, in Doze, charging and not charging; after a restart hub mode comes back. Measure battery over 24 hours and fill in the table in [decision record 0001](implementation/decisions/0001-household-hub.md).
- [ ] Release build: no household anywhere.

### J12 Research (only before switching it on; P2)

- [ ] Release build without a server address: nothing about research shows.
- [ ] Research build: consent, a weekly summary is sent, you can see it, stop, and delete your data; it is gone from the server's database.
- [ ] In the server's database: no names, exact dates or food names.

## Phase 3: Checks across the whole app (2 to 3 days)

### Updates keep data (P0)

- [ ] Install 0.1.0, log foods, diary entries on several days and weights. Install 0.14.0 over it: everything is there and the numbers are the same. (The M0 check by hand.)
- [ ] The same from the version on your own phone, with a copy of your real data. Export a backup first.

### The release build (P0)

R8 removes and renames code, so something that works in debug can break here.

- [ ] J1, J2, J4, J5 and the backup part of J10, quickly, on the release APK.
- [ ] Widget, reminders, cook timers and restart on the release APK.
- [ ] The APK is about 2 MB; no household, no research.

### Android versions

- [ ] The P0 journeys on API 26 and API 37 (Android 17) emulators. API 37 before raising `targetSdk`.
- [ ] Android 13 and newer: notifications denied, then allowed later in settings.

### Phone life

- [ ] Rotate on every main screen, also while typing: input is kept.
- [ ] Process death: Developer options → Don't keep activities, or `adb shell am kill com.calore.tracker` with the app in the background. Come back mid-setup, mid-cook and mid-recipe edit: the same screen with your input.
- [ ] Back button and back gesture on every screen: no dead ends, no closing the app by accident.
- [ ] Largest font and display size: nothing cut off or overlapping on Today, Add food, Kitchen, the week plan and Shop.
- [ ] A small phone, a tablet, split screen.

### Time and dates

- [ ] Midnight with Today open: the day changes (at the latest when you come back to the app).
- [ ] Daylight saving time (last Sunday of March and of October): reminders at the right local time; eat-by dates and diary days don't move.
- [ ] Time zone change: diary day, reminders, cycle dates.
- [ ] Clock set back by a day: nothing breaks.

### Offline

- [ ] Every journey except the online search in airplane mode: no crash, clear messages.
- [ ] Network off in the middle of a search and a scan.

### Privacy (the app's main promise)

- [ ] Watch the app's traffic during J1 to J10, for example with PCAPdroid on the phone (no root needed): only Open Food Facts, plus the hub phone on the home network when in a household. A search sends only the words and the country; a scan only the barcode.
- [ ] Scanning saves no pictures (check the gallery and files).
- [ ] The recent-apps preview with the app lock on (see J7).
- [ ] Exporting a backup shows "This file contains your health data. Keep it somewhere safe."

### Accessibility

- [ ] TalkBack through J1 and J2: every button has a name; numbers are read sensibly.
- [ ] Accessibility Scanner on the main screens: touch targets and contrast, light and dark.

### Lots of data

- [ ] Import the 2-year backup: Today, moving between days, Stats and the weight chart stay quick. Note the cold start time.
- [ ] Time recipe search and Plan my week on the slowest device.

## Phase 4: Keep it tested

- [ ] The CI emulator job from Phase 1, if not done yet.
- [ ] Turn the P0 journeys into Compose UI tests in `app/src/androidTest`: setup → log food → totals; cook → box → Ate it → diary; plan → list → tick → pantry; export → import.
- [ ] Every bug fixed gets a test that failed before the fix.
- [ ] Run the P0 journeys before every version tag.

## Bugs

Write each down at once: phone and Android version, build (debug or release, version), steps, what you expected, what happened, a screenshot. For crashes add `adb logcat -b crash`.

| Severity | Meaning |
| --- | --- |
| P0 | Crash, lost or wrong data (wrong totals, a lost diary, a backup that doesn't restore), private data leaking |
| P1 | A feature doesn't work and there is no way around it |
| P2 | Works with a way around it, or looks wrong |
| P3 | Wording, small layout issues |

## Done when

- [ ] Unit, lint and instrumented tests pass on API 26 and API 35.
- [ ] All P0 journeys pass on the release APK on a real phone and on the API 26 emulator.
- [ ] Updating from 0.1.0 and from your current version keeps all data.
- [ ] A backup exported on one phone restores everything on another.
- [ ] No open P0 or P1 bugs.

| Phase | Time |
| --- | --- |
| 0 Set up | Half a day |
| 1 Automated tests | 1 day, plus fixes |
| 2 Journeys | 3 to 5 days |
| 3 Checks across the app | 2 to 3 days |
| 4 Keep it tested | Ongoing |
