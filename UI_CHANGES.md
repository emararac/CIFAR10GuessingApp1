# CIFAR-10 Guess & Learn: UI redesign + gameplay additions (version 3)

Version 3 of the update. It replaces the earlier UI update completely: copy everything listed under "How to apply".
The AI code (`ImageClassifier`, `NearestNeighbors`) is unchanged.

## Version 3.1 fixes and additions (applied in this zip)
- **Build fix:** the six `Text.*` styles in `values/styles.xml` now have `parent=""`. Without it, AAPT looked for a style called `Text` and failed.
- **AI level follows difficulty:** `ImageClassifier.predict(index, difficulty)`. Easy: the CNN goes with its second choice 55% of the time when it would have been right. Normal: 30%. Hard: 15%. It never makes the AI better, only worse. Results are seeded by image and difficulty so rotation does not change them. Only the CNN is changed; the k-NN fallback is untouched. The AI box shows an "AI level" line. Tune `SLIP_CHANCE` at the top of `ImageClassifier`.
- **Train the CNN yourself:** `tools/train_cifar10_tflite.ipynb` (Google Colab) trains a small CNN and exports `cifar10.tflite` (input 1x32x32x3 float 0-255, output 10 softmax). Put the file in `app/src/main/assets/`.
- **CNN diagnosis:** when the AI falls back to k-NN, the AI box now says why (for example, `cifar10.tflite` missing from assets).
- **CNN model bundled:** `app/src/main/assets/cifar10.tflite` is the MLCommons pretrained ResNet8 (float32 CIFAR-10), so the AI now runs the CNN. Cite: MLCommons Tiny benchmark, image classification.
- Not built or run on a device: I have no Gradle or emulator here.

## What changed in this version
**Look and feel (natural, not "template AI"):**
- All emoji removed everywhere. Wording is plain and short ("Correct.", "Not this time.").
- New palette: warm paper background, deep green accent, terracotta for wrong answers and highlights. Dark mode is a green-black version of the same palette.
- Titles use the built-in serif font; the rest is the normal system font. No images or font files were added.
- Home screen reordered so the Start button is near the top. The old "1-2-3" steps row was removed, and the scoring rules moved into a short note under the Start button.

**Gameplay additions:**

| # | Addition | Where | How it works |
|---|---|---|---|
| 1 | **Quick-answer bonus** | Quiz | Answer correctly in under 5 seconds for +3 points (`System.currentTimeMillis()`) |
| 2 | **Streak bonus** | Quiz | From 3 correct in a row, each correct answer earns +5 |
| 3 | **50/50 lifeline** | Quiz | Once per round, removes half of the wrong answers. Costs 5 points on that question, like the Hint |
| 4 | **Points breakdown** | Quiz result card | Shows how the points were earned, e.g. `+23 points (15 base, +3 quick answer, +5 streak (3 in a row))` |
| 5 | **Live You vs AI tally** | Quiz header | Third pill shows how many each side has right so far |
| 6 | **Feedback animations** | Quiz | Image pops when correct, shakes when wrong; result cards fade in (XML files in `res/anim`) |
| 7 | **Practice mode** | Review screen | "Practice these images" starts a short quiz of only your missed images. A correct answer removes the image from the review list. It never changes scores, badges or the AI record |
| 8 | **Accuracy by category** | Home | Ten bars showing the percent you got right in each category (saved per answer) |
| 9 | **Badges** (6) | Home + end-of-round dialog | First Round, Perfect Round, On a Roll (5 in a row), Machine Beater (beat the AI), Quick Draw (3 quick answers in a round), Hard Mode Hero (7+ correct on Hard). Tiles say EARNED or LOCKED in words |
| 10 | **Rank title** and **all-time You vs AI record** | Home | Kept from version 2, no emoji. Rank thresholds changed to 60 / 120 / 180 because bonuses raise scores |
| 11 | **Fun facts** and **varied reactions** | Quiz | Kept from version 2, reworded |

Max points per round for reference: Easy 100, Normal 150, Hard 200 from base points, plus up to 3 per quick answer and 5 per streak answer.

## Code improvements (no behavior change unless noted)
- **GameData**: every saved-data name is now a constant (`KEY_BEST`, `KEY_MISSED`...), so a typo is a compile error instead of a silent bug. Added `resetProgress()` so Reset lives in one place, `IMAGES_PER_CLASS` instead of the number 7 repeated, and the missed-image save code is shared by `addMissed` and `removeMissed`.
- **QuizActivity**: split one very long `onCreate` and the click listeners into small named methods (`findViews`, `restoreState`, `setupListeners`, `useHint`, `useFiftyFifty`, `scoreCorrectAnswer`, `saveRoundResults`, `showRoundSummary`...). Scoring numbers are named constants at the top of the file. Fixed: the round summary is saved once only, and "new best" and the new-badge text survive a screen rotation.
- **MainActivity**: `onCreate` split into `setupDifficultySpinner`, `setupDarkModeSwitch`, `setupButtons`; stats refresh in `onResume`; ID arrays let one `for` loop fill the 10 category rows and 6 badge tiles.
- **ReviewActivity**: list reloads in `onResume`, so it is current after a practice round.
- Reusable XML: `row_mastery.xml` and `tile_badge.xml` are `<include>`d several times instead of copy-pasting the same XML.

## How to apply
1. Back up your Android Studio project.
2. Copy these over your project (same paths, replace when asked): `app/src/main/res/` (whole folder), `app/src/main/java/com/example/cifarguess/` (`GameData`, `MainActivity`, `QuizActivity`, `ReviewActivity`), and `app/src/main/AndroidManifest.xml`.
3. **Delete** these old files from your project: `res/drawable/bg_primary_button.xml`, `res/drawable/bg_step_circle.xml`.
4. Build > Clean Project, then Run.

## Files that are new or changed
| Area | Files |
|---|---|
| Theme | `values/styles.xml`, `values/colors.xml`, `values/strings.xml`, `color/btn_*_text.xml` |
| Drawables | `bg_hero`, `bg_badge_earned`, `bg_badge_locked` (new/changed); the others from version 2 are unchanged except feedback colors in `colors.xml` |
| Animations (new) | `anim/shake.xml`, `shake_cycles.xml`, `pop.xml`, `fade_slide_up.xml` |
| Layouts | `activity_main` (rewritten), `activity_quiz` (3 pills, two help buttons), `activity_review` (Practice button), `row_mastery` (new), `tile_badge` (new) |
| Java | `GameData`, `MainActivity`, `QuizActivity`, `ReviewActivity` |

## What comes straight from Professor Comitz's slides
LinearLayout (vertical/horizontal, `layout_weight`, `match_parent`/`wrap_content`), TextView attributes, ScrollView, ListView + `ArrayAdapter(context, layoutId, array)` + `OnItemClickListener`,
Spinner, Toast-style event handling with anonymous `OnClickListener`s, explicit Intents with `putExtra`, Activity lifecycle (`onResume`, saving state for rotation), AlertDialog, background Threads, XML resources for layouts/strings/styles
(*is_413_android_ui_layout_fall2026*, *is_413_ListView_wk7_2026*, *android_intents*, *week4 lifecycle*).
Saving data with SharedPreferences was already used in the AI-edition project.

## Beyond the slides: cite these, and consider telling the professor
The project slide says to ask in advance about "additional features or advanced techniques". Mostly XML:

1. **Shape / layer-list / selector / ripple drawables** (rounded cards, buttons). Android Developers, "Drawable resources": https://developer.android.com/guide/topics/resources/drawable-resource ; RippleDrawable: https://developer.android.com/reference/android/graphics/drawable/RippleDrawable
2. **Styles and themes** with `?attr/` color names. "Styles and themes": https://developer.android.com/develop/ui/views/theming/themes
3. **Custom ListView row layout** passed to `ArrayAdapter`. https://developer.android.com/reference/android/widget/ArrayAdapter
4. **Color state list** for disabled-button text: https://developer.android.com/guide/topics/resources/color-list-resource
5. **Vector drawable** for the Spinner arrow: https://developer.android.com/develop/ui/views/graphics/vector-drawable-resources
6. **ProgressBar** (quiz progress and the category bars): https://developer.android.com/reference/android/widget/ProgressBar
7. **View animation XML** (`res/anim`, loaded with `AnimationUtils.loadAnimation`; NEW in version 3). "Animation resources": https://developer.android.com/guide/topics/resources/animation-resource and "View animation": https://developer.android.com/develop/ui/views/animations/view-animation . The slides' "Simple Animation" is a different, Canvas-based idea, so this is outside the slides. To remove it: delete the `if (animate) { ... }` block in `QuizActivity.displayAnswer()` and the four `anim` files.
8. **`<include>`** to reuse a layout (NEW in version 3): https://developer.android.com/develop/ui/views/layout/improving-layouts/reusing-layouts (open this one yourself first; I did not check it)
9. **String resources**: https://developer.android.com/guide/topics/resources/string-resource
10. **Built-in `serif` font family** for titles: `android:fontFamily="serif"` (no extra files).

Pages I opened while writing this: drawable resources, RippleDrawable, view animation, animation resources. Open the rest once before putting them in your APA list.
The car/truck fact is from Krizhevsky (2009), https://www.cs.toronto.edu/~kriz/cifar.html

## What I verified vs. not
- **Verified:** all 33 XML files parse; every `@drawable/@string/@style/@color/@anim/?attr` reference resolves; no unused resources; no emoji left in code, layouts or strings.
- **Verified:** all Java compiles with no warnings against hand-written Android API stubs (that checks my syntax and types, not real Android behavior).
- **Verified:** 18 behavior checks on the new `GameData` logic pass on a fake in-memory SharedPreferences (badge rules and no repeats, category percent, AI record, missed list add/remove/cap at 10, practice rounds, choice counts per difficulty, rank and round titles, reset).
- **Not verified:** I cannot run Gradle or an emulator here, so nothing has been built or seen on a screen. Look especially at: the spacing in the new home cards on a small phone, the three header pills on the quiz, light and dark mode, and rotating during a question and during the final dialog. If a red error appears, send me the first one.
- Still true from your handoff: the CNN model file isn't bundled, so the AI is the k-NN fallback.

## Reminder on course rules
The instructor says generated code is significantly penalized and wants thorough documentation. The files are commented, but you and Ethan
should read each one, be able to explain it, and disclose AI assistance as the course requires.
