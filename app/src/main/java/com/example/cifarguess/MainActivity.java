package com.example.cifarguess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

// Home screen: start a quiz, pick a difficulty, see your progress, and open the review screen.
public class MainActivity extends Activity {

    // The ids of the 10 category rows and 6 badge tiles in activity_main.xml.
    // Keeping them in arrays lets us fill every row with a simple for loop.
    private static final int[] MASTERY_ROWS = {
            R.id.mastery0, R.id.mastery1, R.id.mastery2, R.id.mastery3, R.id.mastery4,
            R.id.mastery5, R.id.mastery6, R.id.mastery7, R.id.mastery8, R.id.mastery9
    };
    private static final int[] BADGE_TILES = {
            R.id.badge0, R.id.badge1, R.id.badge2, R.id.badge3, R.id.badge4, R.id.badge5
    };

    private Spinner difficultySpinner;
    private TextView textLast, textBest, textMissed, textRank, textVersus, textBadgeCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        GameData.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        difficultySpinner = findViewById(R.id.spinnerDifficulty);
        textLast = findViewById(R.id.textLast);
        textBest = findViewById(R.id.textBest);
        textMissed = findViewById(R.id.textMissed);
        textRank = findViewById(R.id.textRank);
        textVersus = findViewById(R.id.textVersus);
        textBadgeCount = findViewById(R.id.textBadgeCount);

        setupDifficultySpinner();
        setupDarkModeSwitch();
        setupButtons();
    }

    // Runs every time the screen comes back (for example after a round), so the numbers stay fresh.
    @Override
    protected void onResume() {
        super.onResume();
        updateStats();
        updateMastery();
        updateBadges();
    }

    private void setupDifficultySpinner() {
        String[] modes = {"Easy · 4 choices", "Normal · 6 choices", "Hard · 10 choices"};
        // Same ArrayAdapter idea from the ListView lesson, but with our own row layouts
        // (res/layout/spinner_item.xml and spinner_dropdown_item.xml) so the colors match the theme.
        ArrayAdapter<String> difficultyAdapter = new ArrayAdapter<>(
                this, R.layout.spinner_item, modes);
        difficultyAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        difficultySpinner.setAdapter(difficultyAdapter);
        difficultySpinner.setSelection(1);
    }

    private void setupDarkModeSwitch() {
        final SharedPreferences prefs = getSharedPreferences(GameData.PREFS, MODE_PRIVATE);
        Switch darkSwitch = findViewById(R.id.switchDark);
        darkSwitch.setChecked(prefs.getBoolean(GameData.KEY_DARK, false));
        darkSwitch.setOnCheckedChangeListener((button, isChecked) -> {
            if (prefs.getBoolean(GameData.KEY_DARK, false) != isChecked) {
                prefs.edit().putBoolean(GameData.KEY_DARK, isChecked).apply();
                recreate();   // rebuild this screen so the new theme is used
            }
        });
    }

    private void setupButtons() {
        Button startButton = findViewById(R.id.buttonStart);
        Button reviewButton = findViewById(R.id.buttonReview);
        Button resetButton = findViewById(R.id.buttonReset);

        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, QuizActivity.class);
                intent.putExtra("difficulty", difficultySpinner.getSelectedItemPosition());
                startActivity(intent);
            }
        });

        reviewButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(MainActivity.this, ReviewActivity.class));
            }
        });

        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Reset your progress?")
                        .setMessage("This clears your scores, category results, badges, record against the AI, "
                                + "and missed images. Your theme choice stays.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Reset", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                GameData.resetProgress(MainActivity.this);
                                updateStats();
                                updateMastery();
                                updateBadges();
                            }
                        }).show();
            }
        });
    }

    // Score tiles, rank title, and the record against the AI.
    private void updateStats() {
        SharedPreferences prefs = getSharedPreferences(GameData.PREFS, MODE_PRIVATE);
        int last = prefs.getInt(GameData.KEY_LAST, 0);
        int best = prefs.getInt(GameData.KEY_BEST, 0);
        textLast.setText(String.valueOf(last));
        textBest.setText(String.valueOf(best));
        textMissed.setText(String.valueOf(GameData.getMissed(this).size()));
        textRank.setText("Rank: " + GameData.rankTitle(best));
        textVersus.setText(GameData.versusText(this));
    }

    // One row per category: name, a bar, and a percent (a dash if never played).
    private void updateMastery() {
        for (int i = 0; i < MASTERY_ROWS.length; i++) {
            View row = findViewById(MASTERY_ROWS[i]);
            TextView name = row.findViewById(R.id.textMasteryName);
            ProgressBar bar = row.findViewById(R.id.progressMastery);
            TextView percentText = row.findViewById(R.id.textMasteryPercent);

            int percent = GameData.masteryPercent(this, i);
            name.setText(GameData.CLASSES[i]);
            if (percent < 0) {
                bar.setProgress(0);
                percentText.setText("–");
            } else {
                bar.setProgress(percent);
                percentText.setText(percent + "%");
            }
        }
    }

    // Each badge tile shows "EARNED" or "LOCKED" in words, so it is not only a color difference.
    private void updateBadges() {
        for (int i = 0; i < BADGE_TILES.length; i++) {
            View tile = findViewById(BADGE_TILES[i]);
            TextView status = tile.findViewById(R.id.textBadgeStatus);
            TextView name = tile.findViewById(R.id.textBadgeName);
            TextView description = tile.findViewById(R.id.textBadgeDesc);

            boolean unlocked = GameData.isBadgeUnlocked(this, i);
            name.setText(GameData.BADGE_NAMES[i]);
            description.setText(GameData.BADGE_DESCRIPTIONS[i]);
            status.setText(unlocked ? "EARNED" : "LOCKED");
            tile.setBackgroundResource(unlocked ? R.drawable.bg_badge_earned : R.drawable.bg_badge_locked);
            tile.setAlpha(unlocked ? 1f : 0.6f);
        }
        textBadgeCount.setText(GameData.countUnlockedBadges(this) + " of " + BADGE_TILES.length + " earned");
    }
}
