package com.example.cifarguess;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

// This class stores the CIFAR-10 images, category names, and the simple game data
// (scores, badges, and statistics) that is saved between launches.
public class GameData {

    // ------------------------------------------------------------------
    // Names used to save things with SharedPreferences.
    // Keeping them in one place avoids typing the same text twice by mistake.
    // ------------------------------------------------------------------
    public static final String PREFS = "cifar_guess_prefs";
    public static final String KEY_BEST = "best_score";
    public static final String KEY_LAST = "last_score";
    public static final String KEY_MISSED = "missed";
    public static final String KEY_DARK = "dark_mode";
    public static final String KEY_WINS_YOU = "wins_you";
    public static final String KEY_WINS_AI = "wins_ai";
    public static final String KEY_TIES = "ties";
    private static final String KEY_SEEN = "seen_";      // + category number, e.g. seen_3
    private static final String KEY_RIGHT = "right_";    // + category number, e.g. right_3
    private static final String KEY_BADGE = "badge_";    // + badge number, e.g. badge_0

    public static final int IMAGES_PER_CLASS = 7;

    // CIFAR-10's official "automobile" class is displayed as "Car" for readability.
    public static final String[] CLASSES = {
            "Airplane", "Car", "Bird", "Cat", "Deer",
            "Dog", "Frog", "Horse", "Ship", "Truck"
    };

    // These hints are for learning, NOT actual predictions by a neural network.
    public static final String[] HINTS = {
            "Look for wings and the long shape of an aircraft.",
            "Look for wheels, windows, and a small road vehicle.",
            "Look for a beak, feathers, or wings.",
            "Look for the face, ears, or body shape of a cat.",
            "Look for long legs, hooves, or antlers.",
            "Look for fur, a snout, and the shape of a dog's head.",
            "Look for a small crouched body, smooth skin, or large eyes.",
            "Look for a mane, long legs, or the outline of a horse.",
            "Look for the shape of a boat or vessel on water.",
            "Look for a cab, large wheels, or a cargo area."
    };

    public static final String[] EXPLANATIONS = {
            "A classifier could learn airplane patterns such as wings, edges, and long silhouettes.",
            "A classifier could learn patterns such as wheels, windows, and vehicle outlines.",
            "A classifier could learn bird patterns such as beaks, feathers, and wings.",
            "A classifier could learn cat patterns such as eyes, ear shapes, and fur texture.",
            "A classifier could learn deer patterns such as long legs, body shapes, and antlers.",
            "A classifier could learn dog patterns such as snouts, ears, and fur texture.",
            "A classifier could learn frog patterns such as rounded bodies, legs, and skin color.",
            "A classifier could learn horse patterns such as long legs, manes, and body outlines.",
            "A classifier could learn ship patterns such as hulls, water backgrounds, and outlines.",
            "A classifier could learn truck patterns such as large wheels, cabs, and cargo shapes."
    };

    // Short facts shown after each answer. Worded as general clues ("often", "can"),
    // except the car/truck fact, which comes from the CIFAR-10 page (Krizhevsky, 2009).
    public static final String[] FUN_FACTS = {
            "Airplanes are often photographed against open sky, so a computer can use the background as a clue, not just the plane.",
            "In CIFAR-10, \"car\" means sedans and SUVs and \"truck\" means big trucks. Pickup trucks are in neither class.",
            "Birds show up in many poses and backgrounds, which makes them harder to learn than one fixed shape.",
            "Cats and dogs are one of the pairs that classifiers most often mix up at this tiny size.",
            "Deer are often photographed in green or brown natural settings. A classifier may use that as a clue, sometimes wrongly.",
            "Dogs come in many breeds, so one class has to cover lots of different looks.",
            "Frogs are small and often green or brown, so color and skin texture are strong clues.",
            "Horses and deer both have long legs, so a classifier may need the whole body shape to tell them apart.",
            "Ship photos usually have water around them, so large blue areas can be a helpful clue.",
            "Trucks are big and boxy, so straight edges and large wheels are clues a classifier can pick up."
    };

    // Short reactions after a guess. They are picked by question number, so the same
    // question shows the same reaction again if the screen rotates.
    public static final String[] CORRECT_CHEERS = {
            "Correct.", "Good eye.", "That's right.", "Nice catch.", "Right on."
    };
    public static final String[] WRONG_CHEERS = {
            "Not this time.", "Close one.", "Tricky one.", "Easy to mix up.", "Missed that one."
    };

    // ------------------------------------------------------------------
    // Badges. Each badge has a name and a short description.
    // The numbers (0 to 5) are the order used in unlockBadges() below.
    // ------------------------------------------------------------------
    public static final String[] BADGE_NAMES = {
            "First Round", "Perfect Round", "On a Roll",
            "Machine Beater", "Quick Draw", "Hard Mode Hero"
    };
    public static final String[] BADGE_DESCRIPTIONS = {
            "Finish a full round",
            "Get all 10 correct",
            "Get 5 correct in a row",
            "Beat the AI in a round",
            "3 quick answers in one round",
            "7 or more correct on Hard"
    };

    // Seven image examples per class, extracted from the course's CIFAR-10 slide.
    // Keep this order: 7 airplanes, 7 cars, 7 birds, etc.
    public static final int[] IMAGES = {
            R.drawable.airplane_01, R.drawable.airplane_02, R.drawable.airplane_03, R.drawable.airplane_04, R.drawable.airplane_05, R.drawable.airplane_06, R.drawable.airplane_07,
            R.drawable.car_01, R.drawable.car_02, R.drawable.car_03, R.drawable.car_04, R.drawable.car_05, R.drawable.car_06, R.drawable.car_07,
            R.drawable.bird_01, R.drawable.bird_02, R.drawable.bird_03, R.drawable.bird_04, R.drawable.bird_05, R.drawable.bird_06, R.drawable.bird_07,
            R.drawable.cat_01, R.drawable.cat_02, R.drawable.cat_03, R.drawable.cat_04, R.drawable.cat_05, R.drawable.cat_06, R.drawable.cat_07,
            R.drawable.deer_01, R.drawable.deer_02, R.drawable.deer_03, R.drawable.deer_04, R.drawable.deer_05, R.drawable.deer_06, R.drawable.deer_07,
            R.drawable.dog_01, R.drawable.dog_02, R.drawable.dog_03, R.drawable.dog_04, R.drawable.dog_05, R.drawable.dog_06, R.drawable.dog_07,
            R.drawable.frog_01, R.drawable.frog_02, R.drawable.frog_03, R.drawable.frog_04, R.drawable.frog_05, R.drawable.frog_06, R.drawable.frog_07,
            R.drawable.horse_01, R.drawable.horse_02, R.drawable.horse_03, R.drawable.horse_04, R.drawable.horse_05, R.drawable.horse_06, R.drawable.horse_07,
            R.drawable.ship_01, R.drawable.ship_02, R.drawable.ship_03, R.drawable.ship_04, R.drawable.ship_05, R.drawable.ship_06, R.drawable.ship_07,
            R.drawable.truck_01, R.drawable.truck_02, R.drawable.truck_03, R.drawable.truck_04, R.drawable.truck_05, R.drawable.truck_06, R.drawable.truck_07,
    };

    // ------------------------------------------------------------------
    // Titles
    // ------------------------------------------------------------------

    // A title based on your best score. The thresholds are spaced out so the top rank
    // needs a strong round on Normal or Hard (bonus points can push a score past 200).
    public static String rankTitle(int best) {
        if (best <= 0) return "New Player";
        if (best < 60) return "Pixel Rookie";
        if (best < 120) return "Image Detective";
        if (best < 180) return "Classifier Pro";
        return "CIFAR Champion";
    }

    // Title of the end-of-round dialog.
    public static String roundTitle(int correct, int total) {
        if (correct == total) return "Perfect round";
        if (correct * 10 >= total * 8) return "Great round";
        if (correct * 2 >= total) return "Solid round";
        return "Keep practicing";
    }

    // ------------------------------------------------------------------
    // Theme and image helpers
    // ------------------------------------------------------------------

    public static int classOfImage(int imageIndex) {
        return imageIndex / IMAGES_PER_CLASS;
    }

    public static void applyTheme(Activity activity) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean dark = prefs.getBoolean(KEY_DARK, false);
        activity.setTheme(dark ? R.style.Theme_Cifar_Dark : R.style.Theme_Cifar_Light);
    }

    // One random image per class, so a full game has 10 questions covering all classes.
    public static ArrayList<Integer> makeRound() {
        Random random = new Random();
        ArrayList<Integer> order = new ArrayList<>();
        for (int classIndex = 0; classIndex < CLASSES.length; classIndex++) {
            order.add(classIndex * IMAGES_PER_CLASS + random.nextInt(IMAGES_PER_CLASS));
        }
        Collections.shuffle(order);
        return order;
    }

    // Practice round: up to 10 of the images the player missed, in random order.
    public static ArrayList<Integer> makePracticeRound(Context context) {
        ArrayList<Integer> order = getMissed(context);
        Collections.shuffle(order);
        while (order.size() > CLASSES.length) {
            order.remove(order.size() - 1);
        }
        return order;
    }

    public static String[] makeChoices(int correctClass, int difficulty) {
        // Easy: 4 choices, Normal: 6 choices, Hard: all 10 choices.
        int count = difficulty == 0 ? 4 : difficulty == 1 ? 6 : 10;
        ArrayList<String> wrongAnswers = new ArrayList<>();
        for (int i = 0; i < CLASSES.length; i++) {
            if (i != correctClass) {
                wrongAnswers.add(CLASSES[i]);
            }
        }
        Collections.shuffle(wrongAnswers);
        ArrayList<String> result = new ArrayList<>();
        result.add(CLASSES[correctClass]);
        for (int i = 0; i < count - 1; i++) {
            result.add(wrongAnswers.get(i));
        }
        Collections.shuffle(result);
        return result.toArray(new String[0]);
    }

    // ------------------------------------------------------------------
    // Missed images (saved as a comma-separated list such as "3,24,50")
    // ------------------------------------------------------------------

    // Save a missed image's index. Don't save the same image twice.
    public static void addMissed(Context context, int imageIndex) {
        ArrayList<Integer> missed = getMissed(context);
        if (!missed.contains(imageIndex)) {
            missed.add(imageIndex);
            saveMissed(context, missed);
        }
    }

    // Used by practice mode when an image is finally answered correctly.
    public static void removeMissed(Context context, int imageIndex) {
        ArrayList<Integer> missed = getMissed(context);
        if (missed.remove(Integer.valueOf(imageIndex))) {
            saveMissed(context, missed);
        }
    }

    private static void saveMissed(Context context, ArrayList<Integer> missed) {
        StringBuilder saved = new StringBuilder();
        for (int i = 0; i < missed.size(); i++) {
            if (i > 0) saved.append(",");
            saved.append(missed.get(i));
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_MISSED, saved.toString()).apply();
    }

    public static ArrayList<Integer> getMissed(Context context) {
        String saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_MISSED, "");
        ArrayList<Integer> missed = new ArrayList<>();
        if (saved == null || saved.isEmpty()) return missed;
        for (String item : saved.split(",")) {
            try {
                int imageIndex = Integer.parseInt(item);
                if (imageIndex >= 0 && imageIndex < IMAGES.length && !missed.contains(imageIndex)) {
                    missed.add(imageIndex);
                }
            } catch (NumberFormatException ignored) {
                // Ignore any damaged saved value.
            }
        }
        return missed;
    }

    // ------------------------------------------------------------------
    // Record against the AI
    // ------------------------------------------------------------------

    public static void recordVersus(Context context, int human, int ai) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = human > ai ? KEY_WINS_YOU : human < ai ? KEY_WINS_AI : KEY_TIES;
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply();
    }

    public static String versusText(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return "You won " + prefs.getInt(KEY_WINS_YOU, 0)
                + "  ·  AI won " + prefs.getInt(KEY_WINS_AI, 0)
                + "  ·  Ties " + prefs.getInt(KEY_TIES, 0);
    }

    // ------------------------------------------------------------------
    // Accuracy by category
    // ------------------------------------------------------------------

    // Call once for every answer given in a normal round.
    public static void recordAnswer(Context context, int classIndex, boolean correct) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_SEEN + classIndex, prefs.getInt(KEY_SEEN + classIndex, 0) + 1);
        if (correct) {
            editor.putInt(KEY_RIGHT + classIndex, prefs.getInt(KEY_RIGHT + classIndex, 0) + 1);
        }
        editor.apply();
    }

    // Percent of answers that were correct for one category, or -1 if it was never played.
    public static int masteryPercent(Context context, int classIndex) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int seen = prefs.getInt(KEY_SEEN + classIndex, 0);
        if (seen == 0) return -1;
        return prefs.getInt(KEY_RIGHT + classIndex, 0) * 100 / seen;
    }

    // ------------------------------------------------------------------
    // Badges
    // ------------------------------------------------------------------

    public static boolean isBadgeUnlocked(Context context, int badge) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_BADGE + badge, false);
    }

    public static int countUnlockedBadges(Context context) {
        int count = 0;
        for (int i = 0; i < BADGE_NAMES.length; i++) {
            if (isBadgeUnlocked(context, i)) count++;
        }
        return count;
    }

    // Checks the finished round against every badge rule. Badges that are earned for the
    // first time are saved, and their names are returned (for example "First Round, On a Roll").
    // An empty string means nothing new was earned.
    public static String unlockBadges(Context context, int correct, int total, int bestStreak,
                                      boolean beatAI, int quickCount, int difficulty) {
        boolean[] earned = new boolean[BADGE_NAMES.length];
        earned[0] = true;                                   // First Round: finishing any round
        earned[1] = correct == total;                       // Perfect Round
        earned[2] = bestStreak >= 5;                        // On a Roll
        earned[3] = beatAI;                                 // Machine Beater
        earned[4] = quickCount >= 3;                        // Quick Draw
        earned[5] = difficulty == 2 && correct >= 7;        // Hard Mode Hero

        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        StringBuilder newlyEarned = new StringBuilder();
        for (int i = 0; i < earned.length; i++) {
            if (earned[i] && !prefs.getBoolean(KEY_BADGE + i, false)) {
                prefs.edit().putBoolean(KEY_BADGE + i, true).apply();
                if (newlyEarned.length() > 0) newlyEarned.append(", ");
                newlyEarned.append(BADGE_NAMES[i]);
            }
        }
        return newlyEarned.toString();
    }

    // ------------------------------------------------------------------
    // Reset
    // ------------------------------------------------------------------

    // Clears everything about progress but keeps the dark-mode choice.
    public static void resetProgress(Context context) {
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        editor.remove(KEY_BEST).remove(KEY_LAST).remove(KEY_MISSED);
        editor.remove(KEY_WINS_YOU).remove(KEY_WINS_AI).remove(KEY_TIES);
        for (int i = 0; i < CLASSES.length; i++) {
            editor.remove(KEY_SEEN + i).remove(KEY_RIGHT + i);
        }
        for (int i = 0; i < BADGE_NAMES.length; i++) {
            editor.remove(KEY_BADGE + i);
        }
        editor.apply();
    }
}
