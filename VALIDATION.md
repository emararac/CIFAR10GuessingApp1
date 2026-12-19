# Local validation

- All resource XML parsed. Java R.id references matched declared XML IDs.
- All 70 image files decoded and matched GameData order.
- Compiled and executed the independent Java NearestNeighbors unit test for exclusion, five votes and top class.
- Python approximation of 8x8 bilinear preprocessing and leave-one-out nearest-neighbor evaluation on all 70 slide crops: 12/70 correct. This is not a device test or full CIFAR-10 accuracy benchmark.
- No Android SDK, Gradle build, emulator, or pretrained CNN binary available locally. CNN path and Android integration require device testing.

## UI update v3 checks
- 33 resource XML files parse; all @drawable/@string/@style/@color/@anim/?attr references resolve; no unused resources; no emoji in code or resources.
- GameData, MainActivity, QuizActivity, ReviewActivity and NearestNeighbors compile (javac 21, -Xlint:all, no warnings) against hand-written Android API stubs.
- 18 logic checks on GameData pass with a fake in-memory SharedPreferences (badges, category percent, AI record, missed/practice lists, choices, titles, reset).
- Not run on a real device or emulator.
