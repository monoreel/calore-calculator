# Research: how to count calorie and supplement intake

What the best way is to count calories and supplements in Calore, what the app already does well, and what to change.

> **Date:** 14 December 2026. This is research, not a plan: nothing here is decided or built.
> **How it was made:** seven research helpers searched the web, one question each. Many official pages (EUR-Lex, NIH, EFSA PDFs, several apps' help pages) refused automated reading, so each claim below carries a mark:
> **[read]** the source page was opened and the text seen; **[search]** seen only in a search result or abstract; **[data]** measured in this repository; **[judgement]** our own reasoning, not a sourced fact.
> Check every **[search]** number against its source before it goes into code.

## 1. Short answer

1. **Calories: keep the method.** Take energy from the label or the database, store a copy per diary entry, never compute it from macros when a stated value exists. That is what the law and the serious apps do.
2. **Fix one data mismatch:** carbohydrate in the 278 built-in USDA foods includes fibre; carbohydrate on EU labels (Open Food Facts) does not. Calories are not affected, carb totals are (section 2.2).
3. **Add plausibility checks** for typed and Open Food Facts values (section 2.3). They catch the common errors: kJ typed as kcal, per-portion typed as per 100 g.
4. **Calorie target: keep the weekly check-in**, but make it careful in the first weeks of a new cut or bulk and after starting creatine, when weight changes are mostly water (section 3).
5. **Supplements: store what is inside, not just "1 tablet".** A product has a serving and a list of ingredients, each with an amount and a unit. Then the day's total per nutrient is exact for supplements (section 4).
6. **Show two numbers, never one:** "from supplements" (exact) and "from food: at least X" (incomplete, because most products list no vitamins or minerals).
7. **Compare with EU reference values and EFSA upper levels in neutral words.** No dose advice, no warnings about medicines (sections 4.3 and 7).
8. **Do not add photo calorie estimates.** Independent tests show errors around a third (section 2.5).

## 2. Counting calories

### 2.1 Energy factors

EU labels must calculate energy with the factors of Regulation (EU) 1169/2011, Annex XIV **[read, on the legislation.gov.uk copy]**:

| Nutrient | kJ/g | kcal/g |
|---|---|---|
| Carbohydrate (except polyols) | 17 | 4 |
| Polyols | 10 | 2.4 |
| Erythritol | 0 | 0 |
| Protein | 17 | 4 |
| Fat | 37 | 9 |
| Salatrims | 25 | 6 |
| Alcohol (ethanol) | 29 | 7 |
| Organic acids | 13 | 3 |
| Fibre | 8 | 2 |

US labels use 4 / 9 / 4 and count fibre inside total carbohydrate **[read, 21 CFR 101.9]**. USDA's energy values use food-specific factors **[read, FAO paper 77]**.

**For Calore:** keep using the stated energy value. Use the table only (a) to fill in energy when a product has macros but no energy, marked as calculated, and (b) for the checks in 2.3.

### 2.2 Carbohydrate and fibre do not mean the same in the two sources

- EU law defines carbohydrate as what humans metabolise, and fibre separately **[search, Annex I of 1169/2011]**. So an EU label's carbohydrate excludes fibre.
- `tools/generic-foods/build.py` reads USDA nutrient 205, "carbohydrate, by difference", which includes fibre **[data]**.
- Result: all 278 USDA foods carry carbs that include fibre; 95 of them have 3 g of fibre or more per 100 g **[data]**.

| Food (built-in) | Carbs now | Fibre | Carbs the EU way |
|---|---|---|---|
| Rolled oats | 67.7 | 10.1 | 57.6 |
| Brown lentils, dry | 63.4 | 10.7 | 52.7 |
| Red kidney beans, dry | 61.3 | 15.2 | 46.1 |
| Wholemeal bread | 42.7 | 6.0 | 36.7 |
| Almonds | 21.6 | 12.5 | 9.1 |
| Chia seeds | 42.1 | 34.4 | 7.7 |

Energy is not affected (it comes from USDA's own energy value). The carb total against the carb target is: a day with oats, lentils and wholemeal bread shows roughly 20–30 g more carbohydrate than the same food logged from labels **[judgement]**.

**Fix to consider:** in the builder, write `carbs = carbohydrate by difference − fibre` (never below 0) for USDA rows and raise the dataset version. Past diary entries keep their copies.

### 2.3 Plausibility checks

Open Food Facts runs its own checks, for example a quality tag when stated energy does not match energy calculated from the other nutrients **[search]**; we could not read its thresholds. Suggested checks for Calore, thresholds are ours **[judgement]**:

| Check | Rule | Likely cause |
|---|---|---|
| Energy vs macros | stated kcal differs from `4×protein + 4×carbs + 9×fat + 2×fibre` by more than 20 % and 20 kcal | wrong value, alcohol, polyols |
| kJ as kcal | stated value ≈ 4.2 × the calculated one | kJ typed in the kcal field |
| Portion as 100 g | macros add up to more than 100 g, or energy above 900 kcal per 100 g | per-portion values typed as per 100 g |

Measured on the built-in foods, the formula lands within 15 % of the stated energy for 219 of 224 foods above 40 kcal **[data]**, so a 20 % limit gives few false alarms. Show a quiet "check this value" hint; never block.

### 2.4 Alcohol

Drinks above 1.2 % alcohol need no nutrition declaration in the EU **[search, Article 16(4)]**, so Open Food Facts often has no energy for them. Energy from the label's strength: `ml × ABV/100 × 0.789 g/ml × 7 kcal/g`, plus sugar. A 0.5 l beer at 5 % has about 138 kcal from alcohol alone **[judgement, from the Annex XIV factor]**.

### 2.5 Where the error really is

| Source of error | Size | Mark |
|---|---|---|
| A US label may understate calories by up to 20 % and stay legal | 20 % | [read, 21 CFR 101.9(g)] |
| EU label tolerances (Commission guidance, December 2012) | not read | — |
| People under-report what they eat (doubly-labelled-water studies) | 18–19 % on average, far more for some | [search, Black 1993] |
| Photo calorie estimates, 4 apps, 102 controlled meals | about 33 % too low | [read, conference abstract 2026, not peer reviewed] |

**For Calore [judgement]:** a missed snack costs more accuracy than a decimal. Effort belongs in fast, complete logging (recent foods, boxes, dishes, quick add: all there) and not in more precision. Store full precision, show whole kilocalories. Skip photo estimates.

### 2.6 Cooked food

Weighing the pot after cooking, as Calore does, is the best home method: it measures the real water loss instead of assuming a yield factor **[judgement]**. USDA publishes cooking-yield tables for meat **[search]** that could serve as a default when the pot was not weighed.

## 3. The calorie target and the weekly check-in

| Part of the method | Finding | Advice |
|---|---|---|
| Mifflin-St Jeor | The most accurate common equation, still wrong by more than 10 % for roughly a quarter of people **[search, Frankenfield 2005 and others]** | Keep. The check-in exists to correct it. |
| Activity multipliers 1.2–1.9 | Convention; categories overlap **[judgement]** | Keep. |
| 7,700 kcal per kg | Right only in the long run. The energy in one kg of weight change is about 4,860 kcal at week 4 of a diet and about 6,570 at week 24 **[read, Thomas 2014]**. Fat is about 9,400 kcal/kg, lean tissue about 1,800 **[read, Hall 2011]** | See below. |
| 28-day window, blend with the formula, 150 kcal step | Nothing found against them. MacroFactor does not publish its window **[read]** | Keep. |
| A day counts from 50 % of the target | Half-logged days pull the average intake down **[judgement]** | Keep; try 75 % on test data. |
| Floors 1,200 / 1,500 kcal | A convention, not a study result **[search]** | Keep as safety floors. |
| Protein | Benefit levels off near 1.6 g/kg, up to 2.2 g/kg is sensible **[read, Morton 2018]** | The 1.2–2.4 range fits. |
| Wearable calorie burn | Errors of 17–50 % in one study **[read]** | Do not feed it into the target. |

**On 7,700 [judgement]:** do not simply lower the constant. The low early values come from water and glycogen leaving in the first weeks; in the middle of a long cut the loss is mostly fat and 7,700 is close. A lower constant would then underestimate maintenance. What goes wrong today is narrower: when a cut starts, weight drops fast, the check-in reads that as a high maintenance (about 100 kcal a day too high for 1 kg lost in 28 days) and may raise the target. Options:

- leave the first 14 days after a goal change out of the trend used by the check-in, or
- use a lower energy value only while the window overlaps those days.

**Creatine:** starting it adds water weight; in one trial body mass rose from 90.4 to 92.1 kg **[search, dose far above the usual 3–5 g]**. The app knows the start date of a supplement of kind `CREATINE`. The check-in could treat the following weeks like the water-retention days of the cycle feature, and the weight chart could mark them. MacroFactor says it down-weights the same effects (carbs, sodium, creatine, menses) **[read]**.

A steady logging bias does not hurt this method: the target is expressed in logged calories, so the bias cancels **[judgement]**.

## 4. Counting supplements

### 4.1 What is missing today

A supplement has one dose and one unit. A multivitamin is "1 tablet", so the app cannot know what is in it. Nothing from supplements reaches a daily total except calories.

### 4.2 Data model

This is how the NIH label database and EU labels are structured **[search]**; entity names are suggestions:

| Entity | Fields |
|---|---|
| Supplement (exists) | add: serving amount and unit ("2 capsules") |
| Supplement ingredient (new) | supplement, nutrient, amount per serving, unit |
| Nutrient (in code, not a table) | unit, EU reference value, upper level, whether the upper level counts supplements only |
| Supplement log (exists) | add: a copy of the ingredient amounts taken, like diary entries copy nutrients |

Rules that prevent wrong totals:

- **One unit per nutrient**, the EU label unit (mg or µg). Accept IU on input and convert: vitamin D 1 µg = 40 IU **[search]**. Vitamin E and vitamin A conversions depend on the form; do not guess, ask for mg or µg.
- **Elemental amounts.** Labels state the mineral itself, not the compound **[search for US; not confirmed for EU]**. "Magnesium citrate 500 mg" is not 500 mg of magnesium (the citrate holds roughly 11–16 %). The input screen should ask for "magnesium (as printed in the table on the label)".
- **Omega-3:** store EPA and DHA in mg, not "fish oil 1000 mg".
- **No reference value** for creatine, caffeine, probiotics or herbs: show the amount only.

### 4.3 Reference values and upper levels

EU reference values for labels, Regulation 1169/2011 Annex XIII **[read, on the legislation.gov.uk copy]**:

| Nutrient | Value | Nutrient | Value |
|---|---|---|---|
| Vitamin A | 800 µg | Potassium | 2,000 mg |
| Vitamin D | 5 µg | Chloride | 800 mg |
| Vitamin E | 12 mg | Calcium | 800 mg |
| Vitamin K | 75 µg | Phosphorus | 700 mg |
| Vitamin C | 80 mg | Magnesium | 375 mg |
| Thiamin | 1.1 mg | Iron | 14 mg |
| Riboflavin | 1.4 mg | Zinc | 10 mg |
| Niacin | 16 mg | Copper | 1 mg |
| Vitamin B6 | 1.4 mg | Manganese | 2 mg |
| Folic acid | 200 µg | Fluoride | 3.5 mg |
| Vitamin B12 | 2.5 µg | Selenium | 55 µg |
| Biotin | 50 µg | Chromium | 40 µg |
| Pantothenic acid | 6 mg | Molybdenum | 50 µg |
| | | Iodine | 150 µg |

These are one value for all adults, the same numbers as the "%" on every EU supplement label, so the user can check the app against the box. EFSA's dietary reference values differ by sex and age and suit personal targets better, at the cost of a larger table.

EFSA upper levels for adults, per day:

| Nutrient | Upper level | Counts | Mark |
|---|---|---|---|
| Vitamin D | 100 µg | food + supplements | [search, EFSA 2023 abstract] |
| Vitamin B6 | 12 mg (was 25 mg) | food + supplements | [search, EFSA 2023 abstract] |
| Selenium | 255 µg (was 300 µg) | food + supplements | [search, EFSA 2023 abstract] |
| Magnesium | 250 mg | **supplements and fortified food only** | [search, SCF 2001, still in EFSA's 2025 overview] |
| Iron | none set; "safe level of intake" 40 mg | food + supplements; not for iron prescribed by a doctor | [search, EFSA 2024 abstract] |
| Zinc | 25 mg | food + supplements | [search, weak] |

Take the remaining nutrients from EFSA's "Overview on tolerable upper intake levels" (version 11, August 2025), which no helper could read. EFSA changed several values in 2023–2024, so older tables on the web are out of date. US values differ (magnesium 350 mg).

### 4.4 Showing the totals

- "From supplements: 25 µg" is exact.
- "From food: at least 3 µg" with a note that most products list no vitamin D. MacroFactor expects about a 25 % gap on daily micronutrient totals for this reason **[read]**.
- Cronometer lets the user switch reports between food only and food plus supplements; users asked for it because a multivitamin fills every bar **[read, its forum]**.
- Only vitamin C, iron and magnesium exist for food today. The USDA files already used by the builder hold many more nutrients for the 278 basic foods (CC0), so calcium, zinc, B12, folate, vitamin D and potassium could be added to the bundled data without a new source **[judgement]**.

### 4.5 Calories in supplements

| Supplement | Energy | Mark |
|---|---|---|
| Protein powder, gainers | full macros; already counted | — |
| Fish oil, MCT | about 9 kcal per g of oil, 9–10 kcal per 1 g capsule | [search] |
| Amino acids (BCAA, EAA) | about 4 kcal per g; "0 kcal" labels are rounding | [search] |
| Gummies, effervescent tablets with sugar | a few kcal each | [judgement] |
| Vitamin and mineral tablets | negligible | — |

### 4.6 What the regularity numbers mean

Creatine works through saturation over about four weeks at 3–5 g a day; time of day is not shown to matter **[search, ISSN 2017]**. For creatine, "27 of 30 days" is the number that counts. For vitamin D or iron the same number shows a habit, not a blood level, which changes over months **[search]**. Reminder apps improve adherence in most trials of a 2025 review of 14 studies **[search]**.

## 5. Where supplement data could come from

| Source | Contents | Licence | Fit |
|---|---|---|---|
| Open Food Facts (used today) | 33,787 products in "dietary supplements" worldwide **[read]**; fields `vitamin-d_100g`, `vitamin-b12_100g`, `calcium_100g`, `zinc_100g`, … also `_serving` **[read]** | ODbL | Best fit, but three vitamin D products checked had no vitamin values **[read, tiny sample]**. Use for the name and barcode; the user types the label table. |
| NIH Dietary Supplement Label Database | US labels with every ingredient, amount and unit; public API, no key documented **[read]** | CC0 **[read]** | US products. Barcode lookup not proven, EU coverage unknown. A new network connection. |
| USDA FoodData Central (used today, offline) | Micronutrients for basic foods | CC0 | Extend the bundled foods (4.4). |
| NutriDatabaze.cz | Public export has no vitamins or minerals **[read]** | not stated | No. |
| FatSecret, Nutritionix, Edamam | Commercial | need a secret key on a server **[read for FatSecret]** | No: Calore has no server. |
| Czech register of notified supplements | No public, downloadable register found **[read]** | — | No. |
| Reading the label with the camera | ML Kit works on the phone | closed source | Ruled out by ground rule 5 in `implementation/README.md`. |
| Health Connect | `NutritionRecord` has 27 vitamin and mineral fields, plus caffeine **[read]**. Medicines exist only inside the separate Medical Records feature; no supplement type **[search]** | — | Later, if at all. |

**Realistic first version [judgement]:** the user types the ingredient table from the box once per product. It takes a minute, works offline and is exact. A barcode can prefill the name.

## 6. Hints that are safe to show

General facts, worded without "you should":

| Hint | Mark |
|---|---|
| Tea and coffee with a meal reduce the iron taken up from it (60–90 % in one study) | [search] |
| Calcium reduces iron uptake when taken together | [search] |
| EFSA considers up to 400 mg of caffeine a day, 200 mg at once, safe for adults; 200 mg a day in pregnancy | [search, EFSA 2015] |
| Caffeine six hours before bed still shortens sleep | [search, Drake 2013] |
| Creatine can raise scale weight through water | [search] |
| Magnesium above 250 mg a day from supplements can cause diarrhoea; splitting the dose is the usual advice | [search, BfR] |

Not supported well enough to show: "take iron every other day" (better uptake in one trial, no difference in haemoglobin in later ones **[search]**) and "vitamin D must be taken with fat" (studies disagree **[search]**).

## 7. Rules to check with a lawyer

Not legal advice; most EU texts could not be read directly.

- **Google Play [read, summary of the policy page]:** every developer fills in the Health apps declaration. An app that is not a medical device must say so, and must tell users to consult a healthcare professional. Only relevant once Calore goes to Play.
- **Medical device line [judgement, sources not read]:** EU guidance MDCG 2019-11 was revised in June 2025 **[read, announcement only]**. Lifestyle and well-being software is outside the regulation. Totals, reference values and general facts stay on that side. Dose advice, "you are deficient", or warnings about a named medicine move toward a regulated device.
- **Health claims [search]:** Regulation 1924/2006 covers commercial communication. If Calore is ever sold or promoted, texts about what a supplement does must match the EU list of authorised claims.
- **Wording other apps use [read]:** MacroFactor: not medical advice, "cannot guarantee the safety or nutritional adequacy" of intake, take care when changing supplement use. Cronometer: "for informational purposes only".
- **Suggested wording for an upper level:** "Your logged vitamin D today is above the upper level EFSA gives for adults (100 µg). This is general information, not medical advice."
- **Eating disorders [search]:** calorie trackers are linked with more disordered-eating symptoms in several studies; cause is not shown. The floors, the fast-cut warnings and hide-numbers mode already answer this. Avoid streaks and rewards for eating less.

## 8. Not verified

- EFSA upper levels other than those in 4.3, and EFSA reference values by age and sex.
- EU label tolerances and rounding rules.
- Whether EU supplement labels must state the elemental amount (Directive 2002/46/EC).
- Open Food Facts' thresholds for its energy checks; how many supplement products there carry vitamin values; the count for Czechia.
- NIH label database: barcode search, rate limits.
- Exact texts of the medical device regulation, the 2025 guidance and the health-claims regulation.
- How Cronometer, Yazio, Lose It! and Kalorické tabulky handle supplements (help pages refused reading).

## 9. Sources

Law and reference values
- Regulation (EU) 1169/2011, Annex XIV (energy factors): <https://www.legislation.gov.uk/eur/2011/1169/annex/XIV>
- Regulation (EU) 1169/2011, Annex XIII (reference values): <https://www.legislation.gov.uk/eur/2011/1169/annex/XIII>
- Regulation (EU) 1169/2011, Annex I (definitions): <https://legislation.gov.uk/eur/2011/1169/annex/I/data.htm>
- US 21 CFR 101.9: <https://www.law.cornell.edu/cfr/text/21/101.9>
- FAO Food and Nutrition Paper 77, chapter 3: <https://www.fao.org/4/Y5022e/y5022e04.htm>
- EFSA overview of upper levels: <https://www.efsa.europa.eu/sites/default/files/2024-05/ul-summary-report.pdf>
- EFSA vitamin D 2023: <https://efsa.europa.eu/en/efsajournal/pub/8145>
- EFSA vitamin B6 2023: <https://www.ncbi.nlm.nih.gov/pmc/articles/PMC10189633/>
- EFSA selenium 2023: <https://pmc.ncbi.nlm.nih.gov/articles/pmid/36698500>
- EFSA iron 2024: <https://efsa.europa.eu/en/efsajournal/pub/8819>
- BfR on magnesium in supplements: <https://www.bfr.bund.de/cm/349/proposed-maximum-levels-for-the-addition-of-magnesium-to-foods-including-food-supplements.pdf>
- EFSA caffeine 2015: <https://efsa.europa.eu/en/efsajournal/pub/4102>

Energy balance
- Thomas et al. 2014, weight loss prediction: <https://pmc.ncbi.nlm.nih.gov/articles/PMC4035446>
- Hall et al. 2011, Lancet: <https://pmc.ncbi.nlm.nih.gov/articles/PMC3880593>
- Morton et al. 2018, protein: <https://pmc.ncbi.nlm.nih.gov/articles/PMC5867436/>
- Helms et al. 2014: <https://pmc.ncbi.nlm.nih.gov/articles/PMC4033492/>
- MacroFactor, expenditure algorithm: <https://macrofactor.com/expenditure-v3/>
- Wearable accuracy: <https://pmc.ncbi.nlm.nih.gov/articles/PMC7251475>

Apps and data
- Photo calorie apps test, 2026: <https://www.healio.com/news/primary-care/20260804/ai-photobased-calorietracking-tools-underestimate-them-by-33>
- MacroFactor on micronutrients: <https://macrofactor.com/micronutrient-tracking>
- Cronometer forum, supplements in reports: <https://forums.cronometer.com/discussion/2673>
- NIH Dietary Supplement Label Database: <https://dsld.od.nih.gov/>
- Health Connect data types: <https://developer.android.com/health-and-fitness/health-connect/data-types>
- Health Connect medical records: <https://developer.android.com/health-and-fitness/health-connect/medical-records>

Supplements
- ISSN position stand on creatine, 2017: <https://jissn.biomedcentral.com/articles/10.1186/s12970-017-0173-z>
- Tea, coffee and iron: <https://pubmed.ncbi.nlm.nih.gov/10999016/>
- Caffeine and sleep (Drake 2013): <https://aasm.org/late-afternoon-and-early-evening-caffeine-can-disrupt-sleep/>
- Reminder apps and adherence, 2025: <https://www.jmir.org/2025/1/e60822>

Rules
- Google Play health apps: <https://support.google.com/googleplay/android-developer/answer/13996823>
- MDCG 2019-11 revision 1: <https://health.ec.europa.eu/latest-updates/update-mdcg-2019-11-rev1-qualification-and-classification-software-regulation-eu-2017745-and-2025-06-17_en>
- MacroFactor health disclaimer: <https://macrofactor.com/health-disclaimer/>
- Cronometer terms: <https://cronometer.com/terms>
