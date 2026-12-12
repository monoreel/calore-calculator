# Calore user test, December 2026

Test of Calore 0.14.0 (versionCode 14) on 11 December 2026, on the owner's real phone and on three Android
emulators on the owner's PC. The test plan was `docs/testing/USER_TEST_PROMPT.md`.

The app was used only through its screens. adb, root and the database were used only to set up, to watch
(read) and to clean up. Nothing was written into the app's database or files to make a check pass.

## 1. Summary

**Results:** 173 checks in 18 areas (A to R): **130 PASS, 13 FAIL, 0 BLOCKED, 30 NOT TESTED**. Of the 13 failed checks, 10 are fixed in draft pull requests (3 of them after the test, on 12 December) and 3 are not fixed. Section 5 checks the 38 milestone "Done when" criteria. Section 6 lists 28 bugs (9 fixed, 19 not fixed) and smaller observations.

**Fixed during the test (6 draft pull requests, each with its own test):**

| Bug | How bad | What was wrong | Pull request |
|---|---|---|---|
| C-1 | Critical | **Every** permission question and every file picker crashed the app (barcode scanner, notifications, backup export and import). | [#7](https://github.com/monoreel/calore-calculator/pull/7) |
| F-1 | High | After "Fill the boxes", going back to the Plan tab showed the finished cook again; filling again made every box a second time. | [#10](https://github.com/monoreel/calore-calculator/pull/10) |
| D-1 | High | The first morning reminder, the 19:00 thaw reminder and the first weekly check-in came a day or a week late, and then at the wrong time (check-in on Mondays at about 04:00). | [#12](https://github.com/monoreel/calore-calculator/pull/12) |
| E-1 | Medium | The recipe search field lost letters while typing ("kureci" became "urecik"). | [#11](https://github.com/monoreel/calore-calculator/pull/11) |
| HH-1 | Medium | Household: the app never asked for permission to show notifications, so the hub notification and every request notification were invisible. | [#8](https://github.com/monoreel/calore-calculator/pull/8) |
| B-2 | Low | Open Food Facts brands showed as raw tags ("xx:Milko"). | [#9](https://github.com/monoreel/calore-calculator/pull/9) |

**Fixed after the test, on the owner's request (12 December 2026, 3 draft pull requests, each with its own test and a re-test on emulators):**

| Bug | How bad | What was wrong | Pull request |
|---|---|---|---|
| HH-2 | Medium-high, data loss | Joining a household sent all bundled recipes, shop products and shops, and could overwrite a real edit made on another phone. | [#14](https://github.com/monoreel/calore-calculator/pull/14) |
| HH-5 | Medium-high | A change got its sync clock when it was sent, not when it was made, so an older offline change won, and the wrong phone was told "someone was faster". Now also the A22 question with "Pick another box" / "Keep it". | [#15](https://github.com/monoreel/calore-calculator/pull/15) (built on #14) |
| B-1 | Medium-high | Food search needed the Czech accents ("ovesne vlocky" found nothing). | [#16](https://github.com/monoreel/calore-calculator/pull/16) |

**The most important problems that are not fixed (they need the owner or a bigger change):**

1. **HH-3 (medium, owner decision):** the app never asks for the person's name, so in the household every
   sentence has an empty name: "From  (Calore)", " bought Banany", "Someone: Accepted".
2. **K-1 (medium):** the home-screen widget does not change after "Ate it" or after switching on hide-numbers,
   until Android's next update (up to 30 minutes). Milestone M9.2 asks for "within a few seconds".
3. **PRIV-1 (medium, owner):** the privacy policy screen in the app shows the **draft**, including
   "Notes for the owner (delete this box before publishing)". It is English only.
4. **HH-4 (medium):** the hub can change the amount of someone else's "Mine, don't touch" pantry item.
5. **HH-6 (medium, found while fixing HH-2):** a phone that joins a household more than 30 days after a change
   never gets that change, because old sync records are deleted once all known phones have them.

## 2. Devices

| Device | What | Android | Used for |
|---|---|---|---|
| Owner's phone | Samsung Galaxy S21 Ultra (SM-G998B), One UI, rooted test phone, screen lock on | 15 (API 35) | Areas A, B, C, D, G, H, J, K (checks of fixes), M (hub only), N (export), O, Q, connected tests |
| Emulator "hub" (emulator-5556) | Android Emulator, Google system image `sdk_gphone64_x86_64`, AE3A.240806.043 | 15 (API 35) | First household hub, then member "Tom"; Czech, dark mode and big font; network capture |
| Emulator "member1" (emulator-5558) | same image | 15 (API 35) | Household member "Karel", later the hub; camera scan of the household QR code (virtual scene); bad input; research |
| Emulator "clonetest" (emulator-5554) | same image | 15 (API 35) | Update from 0.12.0; backup import; cycle and app lock (throwaway PIN and emulated fingerprint); widget; time travel; research; connected tests |

The two household emulators shared one Wi-Fi network (emulator `-wifi-server-port` / `-wifi-client-port`).

**App version:** 0.14.0 (versionCode 14), debug build. Test branch `test/user-simulation-2026-12` at commit
`bb2bde4` (= `migration/local-computer`, which is `main` + pull request #6). From 19:23 the devices ran the
test-branch code plus the fix in #7; from 21:14 (emulators) and 21:45 (phone) a local build with all fixes #7–#11
together; the last checks on the spare emulator also had #12. That local build was never pushed.

## 3. Automatic tests

| What | Where | Result |
|---|---|---|
| Unit tests (`testDebugUnitTest`) | test branch | 372 of 372 pass, 0 skipped |
| Lint (`lintDebug`) | test branch | 0 errors, 12 warnings (all known: newer versions available, `OldTargetApi`) |
| `assembleDebug`, `assembleDebugAndroidTest` | test branch | pass |
| Device tests (`connectedDebugAndroidTest`) | test branch, emulator Android 15 | 110 of 110 pass, 0 skipped |
| Device tests (`connectedDebugAndroidTest`) | test branch, owner's phone | 110 of 110 pass, 0 skipped (Calore was not installed before, so nothing was lost when the run uninstalled it) |

Each fix branch passed the full check before its pull request (unit tests, 0 lint errors, both builds) and the
device tests on an Android 15 emulator:

| Pull request | Unit tests | Lint errors | Device tests on the emulator |
|---|---|---|---|
| #7 permission crash | 372 / 372 | 0 | 112 / 112 |
| #8 household notifications | 372 / 372 | 0 | 113 / 113 |
| #9 Open Food Facts brands | 373 / 373 | 0 | 110 / 110 (first run 109 / 110, see TEST-1) |
| #10 cook fills boxes twice | 372 / 372 | 0 | 111 / 111 |
| #11 recipe search typing | 372 / 372 | 0 | 111 / 111 |
| #12 reminders on time | 372 / 372 | 0 | 113 / 113 (see the note below) |
| #14 household join (HH-2) | 373 / 373 | 0 | 117 / 117 (run together with #15, which is built on it) |
| #15 household clocks (HH-5) | 375 / 375 | 0 | 117 / 117 |
| #16 food search accents (B-1) | 372 / 372 | 0 | 111 / 111 (first run 110 / 111, see TEST-2) |

Note on #12: of four device-test runs, one had the known flaky TEST-1, one stopped because the emulator's own
system restarted, and one failed 19 UI tests with "No compose hierarchies found" because the emulator still had
the screen lock from the fingerprint test. After I removed that lock, all 113 passed.

No test was skipped, switched off or weakened.

## 4. Results per area

Result words: **PASS**, **FAIL** (with a bug ID), **BLOCKED**, **NOT TESTED** (with the reason).
"By hand" numbers were worked out on paper from `algorithms.md`. The full working log, logcat files, network
capture and all screenshots stay on the PC in `build/user-test/` (not committed: they show other apps on the
phone). Only bug screenshots are in `docs/testing/screens/`.

### A. First start, setup, goals, calculator (M0, M1)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| A1 | Setup on first start, 4 steps, every step can be skipped | PASS | phone, 3 emulators |
| A2 | Age from birth date at the birthday boundary (30 today, 29 the day before the birthday) | PASS | A1 |
| A3 | Mifflin-St Jeor: 4 people compared by hand (e.g. man 30 y 180 cm 80 kg moderate: BMR 1,780, TDEE 2,759, target 2,760; woman 36 y 170 cm 70 kg light: BMR 1,422, TDEE 1,955, target 1,950) | PASS | A1, A2 |
| A4 | Lose / maintain / gain / recomp with kg per week and kcal per day (0.5 / 0.75 / 1 %: −385 / −578 / −770 kcal; gain 0.25 % = +193 kcal) | PASS | A3 |
| A5 | 1,200 kcal safety floor | PASS | A3 |
| A6 | Macros from protein per kg (A4 cases 1, 2 and 3: base weight 81 kg for 120 kg; 252 g protein at 1,200 kcal → carbs 0, fat 21 g, warning "Protein is too high for this calorie target") | PASS | A4 |
| A7 | Custom split 30/35/35 of 1,200 kcal = P 90, C 105, F 47 | PASS | |
| A8 | Split that adds up to 110 % is refused | PASS | the message under it is wrong: UI-2 |
| A9 | Katch-McArdle after body fat is known (BMR 1,506, target 1,690) | PASS | D |
| A10 | Daily goals screen ("add up to 1,572 kcal") | PASS | |
| A11 | Profile: body, goal, meal split, diet, allergies, likes, cuisines, cooking habits, budget | PASS | "Breakfast" breaks inside the word: UI-3; likes only by kind: GAP-1 |
| A12 | Hide-numbers mode on Today and on the widget | PASS | K-1 for the widget delay |
| A13 | Hide-numbers mode on every other screen that shows calories | NOT TESTED | time; the UI test covers Today only |
| A14 | Setup step 1 with a wrong height (17070) | PASS | as designed the step can be skipped; the bad value is not used (R-OBS-2) |

### B. Today and the diary (M0, M2)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| B1 | Breakfast, lunch, dinner, snacks; totals against goals by hand (1,461 kcal = 451 + 160 + 850) | PASS | phone |
| B2 | Previous / next day, "Today" button, jump to a date | PASS | |
| B3 | Basic foods offline, Czech and English names ("tvaroh" finds quark) | PASS | |
| B4 | Search without Czech accents ("ovesne vlocky") | FAIL | B-1 (fixed, #16; re-test PASS on 12 Dec), screens/B-1 |
| B5 | Open Food Facts search, Czech products first | PASS | brand tags: B-2 (fixed, #9) |
| B6 | Custom food with checks (letters, too big numbers, unknown sugar shows "—") | PASS | |
| B7 | Quick add, edit, delete and undo | PASS | |
| B8 | Grams and one-tap servings; `52,5` and `150.5` both work | PASS | |
| B9 | A food used once is there next time in airplane mode | PASS | |
| B10 | Friendly message when Open Food Facts can't be reached | PASS | |

### C. Barcode scanner (M2)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| C1 | First open asks Android for the camera | FAIL before #7 (crash C-1), PASS with #7 | logcat |
| C2 | Camera refused → explanation, "Allow the camera" and "Type the code" | PASS | |
| C3 | Type a code by hand: wrong check digit refused; a real code finds the product (Albert oats) | PASS | |
| C4 | Scanner shows the camera picture with hint, light and "Type the code" | PASS | |
| C5 | Scan a real product with the phone's camera | NOT TESTED | needs the owner to point the camera; no answer during the test |
| C6 | Scan a barcode on an emulator poster | NOT TESTED | the virtual camera was used for the household QR code (M); not for a barcode |
| C7 | An unknown product can be added in a moment | NOT TESTED | time |
| C8 | Camera pictures are never saved | PASS | code uses only image analysis; no picture files in the app's storage on the phone |

### D. Body, weight and check-in (M1)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| D1 | Weight history, trend by hand (A6), chart with dots and a line | PASS | phone |
| D2 | Body fat with the tape (US Navy, A5: 24.9 %), the how-to with drawings, wrong input refused | PASS | |
| D3 | Body fat reaches the calculator (Katch-McArdle) | PASS | |
| D4 | Weekly check-in with 17 logged days and 5 weigh-ins: trend 71.0 → 70.3, maintenance 2,154, proposed 2,100 (limited to +150), all as A6/A7 by hand | PASS | spare emulator |
| D5 | "Use it" updates the target and macros (2,100 kcal, P 112, C 282, F 58) | PASS | |
| D6 | Check-in reminder time (emulator time travel) | FAIL | D-1 (fixed, #12) |
| D7 | Body-fat measuring reminder | NOT TESTED | the offer was shown; I chose "No thanks" (it would have crashed before #7) |
| D8 | Check-in history over several weeks | NOT TESTED | only one check-in was made |

### E. Recipes and dishes (M3)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| E1 | About 1,000 recipes, list and search | PASS | 1,004 recipes |
| E2 | Search typing | FAIL | E-1 (fixed, #11), screens/E-1 |
| E3 | Accent-free recipe search ("kureci" finds chicken recipes) | PASS | with #11 |
| E4 | Recipes with my allergens are hidden ("3 recipes are hidden because they contain one of your allergens") | PASS | phone |
| E6 | Recipe page: kcal and macros per serving, allergens, steps (in cook mode); Czech page | PASS | storage times not checked |
| E7 | Scale ×2 for one cook ("The saved recipe doesn't change") | PASS | |
| E8 | 👍 / 👎 after eating and on the recipe page | PASS | |
| E9 | Filter by meal and by diet; show hidden allergen recipes on request; swap an ingredient | NOT TESTED | time |
| E10 | Create, change and delete my own recipe | PASS (automatic UI test only) | `RecipeBuilderTest` |
| E11 | Log "1.5 servings" from Dishes and from the recipe | NOT TESTED | time |

### F. Cooking, boxes and the Kitchen (M4)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| F1 | Cook one recipe: amounts, raw weights, cook mode with one timeline | PASS | |
| F2 | Cook several recipes at once (4 recipes from the plan) | PASS | F-2 shows wrong red lines, screens/F-2 |
| F3 | Timer with exact alarms allowed: rang on time | PASS | |
| F4 | Timer without exact alarms: the app warns "may ring a few minutes late", and the timer rang with the screen off | PASS | |
| F5 | Two recipes with an oven step share the timeline (M4.4) | NOT TESTED | time |
| F6 | Pots: empty pot 1,250 g, full pot 2,150 g → 900 g food | PASS | |
| F7 | Fill equally, by calories (leftover below 40 % is spread), by person ("not enough food" scales boxes down) | PASS | A10 by hand |
| F8 | Fill mixed boxes from several batches (A11) | NOT TESTED | time; unit tests cover A11 |
| F9 | Recipes learn their cooked weight (yield 900 / 957 = 0.9404) | PASS | A9 |
| F10 | Fridge and freezer, eat-by dates | PASS | colours not checked |
| F11 | Ate it (widget, Take it), Ate part, Freeze, Thawed, Move, Throw away with a reason | PASS | |
| F12 | Undo after Ate it | NOT TESTED | time |
| F13 | Filling twice from the Plan tab | FAIL | F-1 (fixed, #10) |
| F14 | Waste log and stats ("1 box thrown away · 972 kcal") | PASS | |
| F15 | People I cook for with their own targets | PASS | message F-OBS-2 |
| F16 | Morning reminder "boxes to eat today" (time travel) | FAIL then PASS | D-1: came a day late; with #12 content and time right |
| F17 | Thaw reminder at 19:00 ("Move AO1 from the freezer to the fridge") | PASS | with #12 |
| F18 | "Is the food in the fridge?" 2 hours after cooking | PASS | |
| F19 | Today shows the boxes to eat first | PASS | the "Planned" card still says "Cook": F-3 |

### G. Week plan, pantry, shopping and stats (M5)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| G1 | "How often do you want to cook?" on the first Plan visit | PASS | |
| G2 | The meal dialog offers prep box, cook fresh, eat out and free; daily kcal and protein against targets | PASS | eat out and free not saved |
| G3 | Plan for the people I cook for | NOT TESTED | time; the hub's plan showed both household members, both called "Me" (HH-3) |
| G4 | Cook on a cooking day fills recipes and amounts and links boxes to meals | PASS | |
| G5 | The week's cost, repeat last week, templates | NOT TESTED | time |
| G6 | Pantry with best-before dates (dairy 5 days) | PASS | |
| G7 | Cooking takes the oldest first; "Use it up" | NOT TESTED | time |
| G8 | Shopping list = plan minus pantry, whole packs, grouped by shop, product per shop | PASS | G-OBS-1, G-OBS-2 |
| G9 | Tick an item into the pantry with the price paid | PASS | |
| G10 | Share the list as text (share sheet, then cancelled) | PASS | |
| G11 | Shops screen, favourite shops, shop per food group | PASS | |
| G12 | Stats: money spent and thrown away per month, cheapest protein | PASS | |

### H. Plan my week (M6)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| H1 | One tap plans the week (phone: about 5–6 seconds on the S21 Ultra) | PASS | |
| H2 | An allergen **never** appears (fish and peanuts: 0 of 12 planned recipes) | PASS | database read |
| H3 | Follows targets (1,690 / 1,690 kcal, 140 / 140 g protein) | PASS | |
| H4 | Reasons per meal ("Protein fits your target", "Has foods you like") | PASS | |
| H5 | Cooking days | PASS | H-OBS-1 |
| H6 | A new user after setup gets a full plan and a shopping list without other steps (M6.3) | PASS | spare emulator |
| H7 | After accepting a check-in, the next plan uses the new target (M6.6) | PASS | 2,100 / 2,100 kcal |
| H8 | Lock and swap meals, regenerate the rest | NOT TESTED | time |
| H9 | Effect of likes / dislikes, 👍 / 👎, budget and what is at home | NOT TESTED | needs many runs to see; time |
| H10 | People I cook for in Plan my week | NOT TESTED | time |

### I. Cycle (M7)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| I1 | Off by default; intro text; switch on | PASS | spare emulator |
| I2 | Log periods; next period as a range (A19 case 1: "next period in 9–11 days") | PASS | |
| I3 | Phase and food tips (luteal) | PASS | |
| I4 | Calendar phases | PASS | |
| I5 | Pill → predictions paused, bleeding still shown (A19 case 4) | PASS | |
| I6 | App lock: no screen lock → clear message; with a lock: fingerprint prompt, locks again after Home, wrong finger stays locked | PASS | emulator fingerprint |
| I7 | App lock with the owner's finger on the real phone | NOT TESTED | needs the owner |
| I8 | Delete all cycle data (database: 0 rows); cycle tables are never synced | PASS | database read |
| I9 | How I feel; Adjust my cycle; irregular cycles | NOT TESTED | time; irregular cycles are covered by unit tests |
| I10 | Planner favours iron / magnesium; weight chart shades water days; check-in leaves them out | NOT TESTED | time |

### J. Supplements (M8)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| J1 | Add a supplement (dose, times, days); checklist on Today with Taken | PASS | phone |
| J2 | Reminder only when switched on; arrives in its 10-minute window with the app in the background | PASS | 21:25 for 21:15 |
| J3 | Taken on the notification logs it ("7 days: 1 of 2") | PASS | |
| J4 | Next reminder kept after an app update | PASS | |
| J5 | Reminders come back after a restart | NOT TESTED | restarting the phone needs the owner's yes; not done on an emulator |
| J6 | Protein powder with calories in the diary; 30-day regularity | NOT TESTED | time |

### K. Home-screen widget (M9)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| K1 | Add "Calore today", 2 × 2 and 4 × 2 | PASS | emulators (Pixel launcher) |
| K2 | Calories ring, protein, the next planned meal, boxes to eat today | PASS | |
| K3 | Ate it on the widget logs the box | PASS | |
| K4 | The widget changes right after Ate it or hide-numbers | FAIL | K-1 |
| K5 | Update after midnight (time travel) | PASS | |
| K6 | On the owner's phone (Samsung launcher) | NOT TESTED | I did not want to change the owner's home screen |

### L. Help research (M10), emulators only

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| L1 | Hidden in the normal build | PASS | |
| L2 | Intro, "18 or older" (No → friendly stop) | PASS | |
| L3 | Nothing chosen for you; "I agree" with nothing chosen sends nothing | PASS | server: 0 rows |
| L4 | The stored consent matches the choice (2 runs, e.g. BODY, CYCLE, NUTRITION, region CZ-20) | PASS | server rows |
| L5 | The weekly report: every field is in policy appendix A, numbers right by hand (avg 2,010 kcal, BMI band, trend −0.3 kg) | PASS | server row |
| L6 | The server stores no name, no IP address, no time stamp (only ISO weeks) | PASS | server tables, log, code |
| L7 | "See what we send" shows exactly what the server got | PASS | L-OBS-1 |
| L8 | Stop sharing: no more reports; old ones stay until deleted | PASS | |
| L9 | Delete my data: the server rows are really gone (participant and reports) | PASS | database read |
| L10 | Stop and delete while offline | NOT TESTED | time |

### M. Household over home Wi-Fi (M11), emulators

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| M1 | Create a household; hub explanation text (M11.5) in English and Czech | PASS | |
| M2 | QR code; join by scanning it (emulator virtual camera) | PASS | |
| M3 | Host confirms the new phone; "Share my targets" is off by default | PASS | |
| M4 | Hub notification with members and last sync | FAIL before #8 (HH-1), PASS with #8 | |
| M5 | Sync both ways: shopping list, pantry, boxes, recipes | PASS | but HH-2 (fixed, #14); plans not checked on their own |
| M6 | Joining sends all bundled data and can overwrite real edits | FAIL | HH-2 (fixed, #14; re-test PASS on 12 Dec) |
| M7 | Labels Mine / Shared / Up for grabs; "Can I have it?" | PASS | HH-4, screens/HH-4 |
| M8 | Cook for me: accept (adds the meal to the plan), decline, suggest another time | PASS | names empty (HH-3) |
| M9 | Buy for me; Send as a message (share sheet, then cancelled) | PASS | |
| M10 | Activity feed in English and Czech | PASS | names empty, screens/HH-3 |
| M11 | Up for grabs on Today, Take it goes into my diary | PASS | |
| M12 | Two phones take the same box while one is offline | FAIL | HH-5 (the wrong phone is told; fixed, #15; re-test PASS on 12 Dec) |
| M13 | "1 change waiting for home Wi-Fi" with Wi-Fi off, synced when back | PASS | |
| M14 | Hand over the hub | PASS | the new hub is told only by a notification that could not show (HH-1) |
| M15 | Remove a member → new code → others scan again | PASS | |
| M16 | The removed phone can no longer sync | NOT TESTED | the removed phone had been reset before |
| M17 | Leave the household | PASS | |
| M18 | Hub mode comes back after an emulator restart | PASS | |
| M19 | Sync while the hub is in deep Doze | PASS | |
| M20 | Privacy: no diary, weight, body, cycle or supplement data on the other emulator | PASS | database read |
| M21 | Phone: household screens in the debug build, create, hub mode, leave | PASS | |
| M22 | Two real phones and the hub's battery over 24 hours (M11.0) | NOT TESTED | stays with the owner |

### N. Backup (M0.5)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| N1 | Export with Android's file picker into a new test folder (4.87 MB, 30 tables) | FAIL before #7 (C-1), PASS with #7 | |
| N2 | Import on another device: the preview, then foods, diary, weights, goals, the plan and the supplements came back (seen on Today) | PASS | the file had all 30 tables |
| N3 | Pantry, shops, shopping list checked on screen after import; cycle data, boxes and ratings | NOT TESTED | not checked one by one; the phone had no cycle data, boxes or ratings when I exported |
| N4 | A broken file → clear message, nothing changed | PASS | |
| N5 | Backup screen texts | FAIL | N-1, screens/N-1 |
| N6 | Export with 10,000 diary entries | NOT TESTED | time |

### O. Settings and the whole app

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| O1 | Czech on all 5 tabs and the main screens | PASS | CZ-1, CZ-2, CZ-3 |
| O2 | Czech plurals (all 30 have one / few / many / other) | PASS | |
| O3 | Dark mode, big font (1.3), landscape | PASS | |
| O4 | Fast Back presses, Back during saving | PASS | |
| O5 | App killed in the background and opened again: same screen, data kept | PASS | typed search text lost (O-OBS-1) |
| O6 | Airplane mode | PASS | |
| O7 | Notifications refused: the switch stays off, no crash | PASS | |
| O8 | About screen, Open Food Facts licence | PASS | |
| O9 | Privacy policy screen | FAIL | PRIV-1, screens/PRIV-1 |
| O10 | Back on every single screen | NOT TESTED | only the main paths |

### P. Update from an older version (emulator)

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| P1 | 0.12.0 (database 11) with data → current version (database 12): diary, plan, cooks, pantry, shopping list, weight, stats kept; no crash | PASS | |
| P2 | Update from v0.1 (M0.2, M1.1 by hand) | NOT TESTED | the automatic migration tests cover it |

### Q. Privacy and network

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| Q1 | Network capture on the hub emulator: no connection from Calore to the internet (only Android's own traffic) | PASS | the capture sees only the internet link, not the household Wi-Fi |
| Q2 | Research test talked only to the local test server | PASS | |
| Q3 | Logcat (phone, 2.5 hours, 50 MB): no food names, weights, birth date, allergens, supplements or barcodes from Calore | PASS | Q-OBS-1 |
| Q4 | Camera pictures are never saved | PASS | C8 |
| Q5 | Household privacy (M20) | PASS | |

### R. Bad input and stress

| # | Check | Result | Evidence / bug |
|---|---|---|---|
| R1 | Weight: letters, 0, negative, 99999, 1e5 → "Enter 20 to 500 kg", nothing saved | PASS | |
| R2 | Custom food: empty, huge, negative values; 156-character name kept as 120 | PASS | |
| R3 | Amount 0, −1, 100000, letters | PASS | |
| R4 | Double tap Save, triple tap Add → one row | PASS | |
| R5 | Many entries (17 days of quick adds through the screens) | PASS | |

## 5. Milestone acceptance criteria ("Done when")

| Task | Criterion (short) | Result |
|---|---|---|
| M0.1 | Migration tests | PASS (automatic) |
| M0.2 | Upgrade keeps foods, diary, weights | PASS from 0.12.0 by hand; from v0.1 NOT TESTED (automatic tests only) |
| M0.3 | Converters and Money unit tests | PASS (automatic) |
| M0.4 | Czech everywhere, no `MissingTranslation` | PASS with findings (CZ-1, CZ-2, PRIV-1 English policy) |
| M0.5 | Backup round trip; broken file message; 10,000 entries without freezing | PASS for the first two; 10,000 entries NOT TESTED |
| M0.7 | Hidden features stay hidden | PASS in the normal debug build (research); release build NOT TESTED |
| M0.8 | Signed release from a tag | NOT TESTED (waiting for the owner's signing key) |
| M1.1 | Profile migration, same targets after upgrade | PASS (automatic); upgrade from v0.1 NOT TESTED |
| M1.2 | Setup UI test; skipping keeps defaults | PASS (automatic and by hand) |
| M1.3 | A2–A4 cases | PASS (automatic and by hand) |
| M1.4 | A5; calculator uses Katch-McArdle | PASS |
| M1.5 | Chart dots and line; A6 | PASS |
| M1.7 | A7; scheduling; accepting updates targets | A7 and accepting PASS; scheduling FAIL (D-1, fixed in #12) |
| M1.8 | Hide-numbers on Today | PASS |
| M1.9 | Everything reachable; navigation tests | PASS |
| M2.1 | Food migration and tests | PASS (automatic) |
| M2.2 | "kuřecí prsa" and "chicken breast" find the same food | automatic test PASS; by hand Czech **without** accents fails (B-1, fixed in #16); typing Czech letters through adb is not possible |
| M2.4 | Scan a known product in under 2 s; offline; parser tests | phone camera scan NOT TESTED (owner); typed code and offline PASS; parser tests PASS |
| M2.5 | Quick add | PASS |
| M3.1 | Recipe nutrition unit tests | PASS (automatic) |
| M3.2 | Recipe builder UI test | PASS (automatic) |
| M3.4 | Starter pack test | PASS (automatic) |
| M4.1 | A9–A13 cases | PASS (automatic); A9 and A10 also by hand |
| M4.4 | Oven timeline for two recipes; timers with the app closed | timeline NOT TESTED; timer with the screen off and the app in the background PASS; app swiped away NOT TESTED |
| M4.5 | Filling examples | PASS (automatic); other numbers by hand PASS |
| M4.7 | Ate it / Ate part accounting and undo | Ate it and Ate part PASS by hand; undo NOT TESTED |
| M5.3 | Week planned by hand for two people | NOT TESTED by hand (the planner was used) |
| M5.5 | 3 packs of chicken → 1,500 g → 350 g left | NOT TESTED exactly; ticking into the pantry PASS |
| M5.6 | Seeded product shown; Pick a product | PASS; "after one pick it appears every time" NOT TESTED |
| M5.7 | A16 end to end | PASS (automatic and by hand) |
| M6.3 | New user → full plan and list | PASS |
| M6.6 | New target used by the next plan | PASS |
| M7.2 | A19 cases | PASS (automatic; cases 1 and 4 by hand) |
| M8.4 | Reminder in its window; Taken logs it | PASS |
| M9.2 | Widget updates within a few seconds; Ate it logs | Ate it PASS; update FAIL (K-1) |
| M10.2 | Can't agree without a category; consent stored as chosen | PASS |
| M10.5 | Stop and delete; server has no rows afterwards | online PASS; offline NOT TESTED |
| M11.0 | Decision record with measured battery numbers | NOT TESTED (real phones, owner) |

## 6. Bugs

Severity: critical = crash or data loss for everyone; high = wrong data or a main feature broken; medium = a
feature works badly; low = looks wrong or confusing.

### Fixed (draft pull requests)

**C-1 (critical): every permission question and every file picker crashes the app.**
Steps: phone, first time "Scan a barcode" (camera not yet allowed) → the app closes. Also notifications
(reminders, timers, supplements, body-fat reminder) and backup export and import.
Cause: `MainActivity` is a `FragmentActivity` (for the fingerprint prompt). `androidx.biometric` 1.1.0 brought
an old `androidx.fragment` 1.2.5, which refuses the request codes that the newer Activity library uses.
Fix: biometric 1.1.0 → 1.4.0. Test `ActivityResultRequestCodeTest`. → [#7](https://github.com/monoreel/calore-calculator/pull/7)

**F-1 (high): the cook can be filled into boxes twice.** After "Fill the boxes" the Plan tab still held the
finished cook; "Fill the boxes" there again made every box again (a 1,600 g pot became 4 × 800 g).
Test `CookFinishTest`. → [#10](https://github.com/monoreel/calore-calculator/pull/10)

**D-1 (high): reminders start a day or a week late.** The repeating WorkManager jobs had a "flex window";
WorkManager adds (period − flex) to the first run. So the first "boxes to eat today" reminder came a day late and
then every day at 06:45; the 19:00 thaw reminder a day late and then at 18:15; the weekly check-in a week late
and then on Mondays at about 04:00; the research report a week late. Seen on the emulator with time travel
("Delaying execution … because it is being executed before schedule"). Test `ReminderFirstRunTest`.
After the fix, on the emulator: thaw planned for 19:00:00, check-in Monday 07:00:00, research Monday 06:00:00,
and they ran at those times. → [#12](https://github.com/monoreel/calore-calculator/pull/12)

**E-1 (medium): the recipe search field loses letters.** "kureci" typed on the phone became "urecik" or "i".
The field took its value from a state computed in the background over all 1,007 recipes, so keystrokes were
overwritten. Test `RecipeSearchTypingTest`. Screenshot: `screens/E-1-search-loses-letters.jpg`.
→ [#11](https://github.com/monoreel/calore-calculator/pull/11)

**HH-1 (medium): household notifications never asked for permission (Android 13+).** The hub notification
(members, last sync), the request notifications and "This phone is the hub now" after a hand-over could not
show. Test `HouseholdNotificationPermissionTest`. → [#8](https://github.com/monoreel/calore-calculator/pull/8)

**B-2 (low): Open Food Facts brands show as "xx:Milko".** Test in the parser tests.
Foods saved before the fix keep the old brand text. → [#9](https://github.com/monoreel/calore-calculator/pull/9)

**Fixed after the test (12 December 2026).** The owner asked to fix HH-2, HH-5 and B-1. Each fix has a test that
fails on the old code and passes now. The household fixes were re-tested on 2 emulators, B-1 on an emulator's
screens, with one test app that had all fixes together (not pushed).

**HH-2 (medium-high, data loss): joining a household sends all bundled data and can overwrite real edits.**
Joining (and creating) called `SyncStore.snapshotAll()`, which marked every row of every shared table as changed,
also the 1,004 bundled recipes (with 9,452 ingredients and 4,628 steps), 262 shop products and 10 shops. A new
member showed "15357 changes waiting for home Wi-Fi" and waited about 3.5 minutes; a third phone downloaded
46,132 changes. Proven loss: the hub renamed a bundled recipe; a new phone joined; its snapshot gave the
untouched recipe a newer clock; after the confirm, the hub's edit was gone on every phone.
*Fix:* bundled rows nobody changed are left out, and what a phone had when it joined gets the oldest possible
clock, so it never wins over a change made in the household. *Re-test:* the hub renamed a bundled recipe, a phone
with fresh app data joined; it sent 1 change (not 15,357), was synced 20 seconds after the confirm, the household
holds 101 changes, and the edit is kept on both phones. → [#14](https://github.com/monoreel/calore-calculator/pull/14)

**HH-5 (medium-high): offline changes get a later clock than they should.** Clocks were given when changes were
sent (`SyncStore.flush`), not when they were made. Test: Tom (offline) ate box AO1 at 22:13:51; the hub took it at
22:13:58; when Tom came back online, Tom was told "Someone was faster" although Tom was first. In general an older
offline edit beat a newer online edit. Also the A22 text with the box code and the "pick another box / keep it"
buttons was not built. *Fix:* each change records when it was made (database version 13) and gets its clock
from that. The later taker gets a notification and a card on the Household screen: "Anna had already taken box C3.
Did you eat a different box?" with **Pick another box** (the diary entry moves to the box picked) and **Keep it**.
*Re-test:* Tom (offline) took SB1 at 17:40:10, the hub took it at 17:40:52; after the sync the hub was asked
("Someone had already taken box SB1…", "Someone" because of HH-3) and Tom was not. Pick another box → SB2 moved
the hub's diary entry to SB2. Screenshots: `screens/HH-5-fixed-taken-first-card.jpg`,
`screens/HH-5-fixed-pick-another-box.jpg`. → [#15](https://github.com/monoreel/calore-calculator/pull/15)

**B-1 (medium-high): food search needs Czech accents.** "ovesne vlocky" found nothing; "ovesné vločky" existed.
`FoodDao.search` used SQL `LIKE` on the typed phrase. *Fix:* the food search ignores accents and case like the
recipe search; no database change. *Re-test:* "ovesne vlocky" shows the basic food (screenshot
`screens/B-1-fixed-search-without-accents.jpg`). Not yet checked on the owner's phone (it was not connected).
Before: `screens/B-1-search-without-accents.jpg`. → [#16](https://github.com/monoreel/calore-calculator/pull/16)

### Not fixed

**HH-6 (medium, found while fixing HH-2): a late new phone misses old changes.** Sync records older than
30 days are deleted once every known phone has them. A phone that joins later never gets those changes, so it
can miss, for example, a recipe edit made two months ago. This is older than the fixes; it needs its own plan.

**HH-3 (medium, owner decision): no name for the person.** Setup, Profile and Household never ask for a name, so
the household shows " (this phone)", "From ", "For ", " bought Banany", "Someone: Accepted", "Make 's phone the
hub?", and both people are "Me" in the hub's plan. Both emulators were listed as "Google sdk_gphone64_x86_64".
A name field changes what users see, so I did not add one. Screenshot: `screens/HH-3-no-names.jpg`.

**HH-4 (medium): the hub can change someone else's "Mine, don't touch" pantry item.** The item still has an
editable amount and Save; the change synced to the owner's phone. This goes around "Can I have it?".
Screenshot: `screens/HH-4-edit-someone-elses-item.jpg`.

**K-1 (medium): the widget does not refresh.** After "Ate it" (in the app or on the widget) or switching on
hide-numbers, the widget kept the old numbers until Android's next widget update (up to 30 minutes).
Cause: `TodayWidget.provideGlance` loads the data once before `provideContent`. Fix idea: collect a Flow of the
data inside `provideContent`.

**PRIV-1 (medium, owner): the privacy policy screen shows the draft.** "DRAFT 0.1 … Not legal advice", "fill in
everything in [square brackets]" and "Notes for the owner (delete this box before publishing)". English only in
the Czech app. Waits for the owner's input #4. Screenshot: `screens/PRIV-1-draft-policy.jpg`.

**F-2 (low-medium): wrong "not enough food" lines when cooking from the plan.** Four red lines "There is not
enough food, so every box is a little smaller" although every recipe was cooked to exactly the planned weight.
Boxes from the plan are sized to the meal target (507 kcal) while the planner gave the recipe 505 kcal. The lines
don't say which recipe, and the "Calories per box" field is shown although the plan decides.
Screenshot: `screens/F-2-not-enough-food.jpg`.

**GAP-1 (medium, owner):** Profile "Foods you like / don't like" offers only kinds of food (Vegetables, Meat …),
not single foods, although M1.2 said single foods come with M2.

**F-3 (low):** after cooking from the plan, Today's "Planned" card still says "Cook: … · Recipe" for meals that
now have a box.

**N-1 (low, text):** the Backup screen says it saves "your foods, diary and weights" and "Not in the backup yet:
your daily goals and calculator inputs". Both are wrong: goals, profile, recipes, plans, pantry, shopping list and
supplements are saved and come back. The import preview also lists only foods, diary and weights.
Screenshot: `screens/N-1-backup-text.jpg`.

**UI-1 (low):** Today has an empty gap of about 80 dp above the summary card when no optional card shows (each
empty optional item still gets 12 dp spacing). Screenshot: `screens/UI-1-today-gap.jpg`.

**UI-2 (low):** in the calculator, a split of 110 % correctly shows "It must add up to 100%", but also "Choose your
sex and fill in birth date, height and weight…" although all are filled. Screenshot: `screens/UI-2-split-message.jpg`.

**UI-3 (low):** Profile meal split: "Breakfast" breaks inside the word ("Breakfas / t") on a 1080 px phone. The
widget shows "Nic naplán/ováno" in Czech with big font. Screenshot: `screens/UI-3-breakfast-wraps.jpg`.

**UI-5 (low):** a Kitchen box line in Czech wraps so that the second line starts with " · Plán: …".

**CZ-1 (owner, Czech wording):** the Czech texts mix formal "vy" (about 42 texts, e.g. "Vaše vlastní potravina")
and informal "ty" (about 10, e.g. "Chutná ti?", "Tvoje alergie"). **CZ-3:** "Denní přehled, a připomínky, když
chceš" (comma before "a", informal). Czech texts use English quotes “…” instead of Czech „…“.

**CZ-2 (low):** a box keeps the recipe name in the language that was active when it was cooked.

**DATA-1 (low, owner data):** some bundled shop products have a Romanian name ("Piept de pui dezosat ecologic",
Albert) or an English one ("Long grain rice", Tesco); some come in lowercase ("rukola", "pilos").

**TEST-1 (low):** the device test `ResearchConsentTest.under18CantTakePart` is flaky ("Continue" not found once
in several runs). I did not change it.

**TEST-2 (low):** the device test `RecipeBuilderTest.createEditAndDeleteARecipe` looks for the food search field
right after it opens, without waiting. It failed once while the PC was busy building, and passed 4 times after.
I did not change it.

### Observations (not bugs, or for the owner to decide)

- **HH-OBS-1 (re-test, 12 Dec):** after leaving a household and creating a new one, the hub's Household screen
  still shows the old message "The hub phone wasn't found…" from the old household.
- **HH-OBS-2 (re-test, 12 Dec):** creating a new household also shares an old open "Cook for me" request from the
  previous household; the new member got "Request from ?" for it.
- **R-OBS-2:** setup step 1 continues with a wrong height; by design (every step can be skipped), the bad value is
  simply not used.
- **O-OBS-1:** after Android kills the app in the background, the typed search text is gone.
- **F-OBS-1:** "Make the leftover an extra box" can be switched on but changes nothing below 40 % (A10). Confusing.
- **F-OBS-2:** People I cook for: with only calories and protein typed, the message asks for "sex, birth date…
  or type the targets" but does not say carbs and fat are missing.
- **G-OBS-1:** with a default shop for a food group but no known product, the line stays under "No shop chosen".
- **G-OBS-2:** tiny amounts of staples on the list (salt 9.9 g, bay leaf 0.6 g).
- **G-OBS-3:** the screen lists Albert before Lidl, the shared text Lidl before Albert.
- **H-OBS-1:** with 3 cooking sessions and 2 chosen days, the planner uses other days; the dialog shows the days
  it will use but doesn't say the chosen day is ignored.
- **L-OBS-1:** "See what we send" shows the raw JSON (correct, but hard to read for most people).
- **T-OBS-1:** the "Time's up" timer notification stays after the cook is finished.
- **D-OBS-3:** a repeating job's next run is counted from when the last run really started, so one late run moves
  the later ones too (WorkManager behaviour; not changed by #12).
- **HH-OBS-1:** "15357 changes waiting" has no thousands separator; buying a "Buy for me" item does not close the
  request; the hub list keeps a reset phone as a member until the host removes it; members sync once a minute, so
  a new request can take up to a minute ("Sync" syncs at once).
- **HH-OBS-2:** a member's household screen said "Last sync at 22:28" while the hub row said "20:18".
- **Q-OBS-1:** Android's autofill service receives the screen structure when a field is focused (standard
  Android). Sensitive fields could opt out of autofill.
- **Accessibility:** selected filter chips report "not selected" in the accessibility tree; not checked with
  TalkBack.
- Stats round money to whole crowns (25 Kč for 24,90 Kč). Foods only looked up (not logged) show under "Recent".
  A typed pantry item without a food gets "best before" in 6 months.

## 7. What needs the owner

1. **Review and merge the nine fix pull requests** #7, #8, #9, #10, #11, #12, #14, #15 and #16 (all built on #6;
   #8 is built on #7 and #15 on #14).
2. **Decide:** a name field for the person (HH-3); the final privacy policy and its Czech text (PRIV-1, your
   input #4); single foods in likes and dislikes (GAP-1); the Czech form of address "vy" or "ty" (CZ-1);
   the shopping-list behaviour in G-OBS-1 and G-OBS-2.
3. **Bigger fix that needs a plan:** HH-6 (a phone joining late misses old changes). It is in the household
   feature, which is still only in debug builds. (HH-2 and HH-5 are fixed: #14, #15.)
4. **Smaller fixes that could be done next without your decision:** K-1 (widget refresh), HH-4 (lock the amount
   of someone else's item), F-2, F-3, N-1, UI-1, UI-2, UI-3, UI-5, TEST-1, TEST-2, HH-OBS-1. (B-1 is fixed: #16.)
5. **Checks only you can do:** scan a real product with the phone camera (C5); the cycle lock with your finger
   (I7); the household on two real phones and the hub's battery over a day (M11.0); restart the phone and check
   the supplement reminder comes back (J5).
6. **Data:** the shop product names in DATA-1.
7. **The test app on your phone:** Calore (debug build with fixes #7–#11) is still installed with test data
   ("Anna", a test supplement "Vitamin D3" with reminders at 08:00 and 21:15). The owner said to keep it
   (12 December).

## 8. What was not tested, and why

- Everything marked NOT TESTED in the tables above. The main reasons: time (one day for 18 areas), the owner's
  part (camera, fingerprint, real phones, phone restart), and things I chose not to do on the owner's phone
  (adding a widget to the home screen, restarting it).
- Typing Czech letters (č, ř, ž …) through adb is not possible, so Czech typing was checked only without accents.
- The household Wi-Fi traffic between the emulators was not in the network capture (the emulator captures only
  its internet link). Its content is encrypted by the app's design; I checked the result in the databases instead.

## 9. Notes about the test itself

- **Research test (L):** for this test only, I used a temporary debug-only network security config that allowed
  plain `http://` only to the PC itself (the emulator's special address for its host computer), in a throwaway copy of the code. It was never
  committed and was deleted afterwards. The test APK got the server address only on the command line and was
  installed only on emulators, never on the phone; afterwards the emulators got the normal build again. The local
  server and its PostgreSQL database (Docker) were stopped and deleted, and Docker Desktop was quit, as it was
  before the test. `git grep researchServerUrl` shows only lines that are already on `main`, with no address.
- **Time travel** was done only on emulators; their clocks are back on automatic time. The phone's date and time
  were never changed.
- **One slip on the phone:** early in the test, one blind "Back" key press went into the phone's own Settings
  search, and two "delete" key presses may have removed two characters of the text in that search field. Nothing
  else in Settings was changed. After that I never pressed keys on the phone without checking the screen first.
- **Phone settings:** animations, "stay awake while charging", font size, dark mode, rotation and screen timeout
  are back to the values from before the test. The test folder `Download/CaloreUserTest` with the backup file was
  deleted.
- **Emulators:** stopped. They still exist (AVDs "clonetest", "hub", "member1"); delete them only if you want to.
- Nothing was sent to anyone. Share sheets were opened and cancelled. Open Food Facts got only a few searches.
