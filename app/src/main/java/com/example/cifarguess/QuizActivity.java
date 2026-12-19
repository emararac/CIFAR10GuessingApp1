package com.example.cifarguess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;

// Quiz screen: show an image, take a guess, reveal the label, and explain it.
// This class has two modes:
//   normal round  - one random image per category, scores and badges are saved
//   practice mode - only images you missed before; a correct answer removes the image from the list
public class QuizActivity extends Activity {

    // ------------------------------------------------------------------
    // Scoring rules. Change these numbers to rebalance the game.
    // ------------------------------------------------------------------
    private static final int QUICK_SECONDS = 5;     // answer this fast for a bonus
    private static final int QUICK_BONUS = 3;
    private static final int STREAK_NEEDED = 3;     // correct in a row needed for the streak bonus
    private static final int STREAK_BONUS = 5;
    private static final int HELP_COST = 5;         // Hint and 50/50 each lower the points by this much

    // ------------------------------------------------------------------
    // Views
    // ------------------------------------------------------------------
    private TextView textProgress, textScore, textStreak, textTally;
    private TextView textHint, textFeedback, textLearn, textAI;
    private ImageView imageQuestion;
    private ListView listChoices;
    private Button buttonHint, buttonFifty, buttonNext;
    private View answerPanel, resultPanel;
    private ProgressBar progressQuiz;

    // ------------------------------------------------------------------
    // State for the whole round
    // ------------------------------------------------------------------
    private ArrayList<Integer> imageOrder;      // image numbers, in the order they are asked
    private int questionNumber = 0;
    private int difficulty = 1;                 // 0 = Easy, 1 = Normal, 2 = Hard
    private boolean practice = false;
    private int score = 0;
    private int streak = 0;
    private int bestStreak = 0;
    private int quickCount = 0;                 // how many quick-answer bonuses were earned
    private int humanCorrect = 0;
    private int aiCorrect = 0;
    private int aiAttempted = 0;
    private int cnnAttempts = 0;
    private int practiceCleared = 0;            // images removed from the review list in practice mode
    private boolean fiftyUsedThisRound = false;
    private boolean roundFinished = false;
    private boolean resultSaved = false;        // makes sure a round is saved only once, even after rotation
    private boolean newBestScore = false;
    private String newBadges = "";

    // ------------------------------------------------------------------
    // State for the current question
    // ------------------------------------------------------------------
    private boolean answered = false;
    private boolean hintUsed = false;
    private boolean fiftyUsedThisQuestion = false;
    private String selectedAnswer = "";
    private String pointsSummary = "";          // for example "+18 points (15 base, +3 quick)"
    private String[] currentChoices;
    private long questionStartTime;

    // The classifier's answer for the current image (it runs on a background thread).
    private ImageClassifier.Prediction prediction;
    private boolean predictionReady = false;

    // ==================================================================
    // Setup
    // ==================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        GameData.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        findViews();

        if (savedInstanceState == null) {
            startNewRound();
        } else {
            restoreState(savedInstanceState);
        }
        if (imageOrder == null || imageOrder.isEmpty()) {
            finish();       // nothing to ask (for example, practice mode with an empty review list)
            return;
        }

        setupListeners();
        showQuestion();
        if (roundFinished) finishGame();
    }

    private void findViews() {
        textProgress = findViewById(R.id.textProgress);
        textScore = findViewById(R.id.textScore);
        textStreak = findViewById(R.id.textStreak);
        textTally = findViewById(R.id.textTally);
        textHint = findViewById(R.id.textHint);
        textFeedback = findViewById(R.id.textFeedback);
        textLearn = findViewById(R.id.textLearn);
        textAI = findViewById(R.id.textAI);
        imageQuestion = findViewById(R.id.imageQuestion);
        listChoices = findViewById(R.id.listChoices);
        buttonHint = findViewById(R.id.buttonHint);
        buttonFifty = findViewById(R.id.buttonFifty);
        buttonNext = findViewById(R.id.buttonNext);
        answerPanel = findViewById(R.id.answerPanel);
        resultPanel = findViewById(R.id.resultPanel);
        progressQuiz = findViewById(R.id.progressQuiz);
    }

    private void startNewRound() {
        difficulty = getIntent().getIntExtra("difficulty", 1);
        practice = getIntent().getBooleanExtra("practice", false);
        imageOrder = practice ? GameData.makePracticeRound(this) : GameData.makeRound();
    }

    // Restores the round after a phone rotation or similar Activity recreation.
    private void restoreState(Bundle saved) {
        difficulty = saved.getInt("difficulty", 1);
        practice = saved.getBoolean("practice", false);
        imageOrder = saved.getIntegerArrayList("image_order");
        questionNumber = saved.getInt("question", 0);
        score = saved.getInt("score", 0);
        streak = saved.getInt("streak", 0);
        bestStreak = saved.getInt("best_streak", 0);
        quickCount = saved.getInt("quick_count", 0);
        humanCorrect = saved.getInt("human_correct", 0);
        aiCorrect = saved.getInt("ai_correct", 0);
        aiAttempted = saved.getInt("ai_attempted", 0);
        cnnAttempts = saved.getInt("cnn_attempts", 0);
        practiceCleared = saved.getInt("practice_cleared", 0);
        fiftyUsedThisRound = saved.getBoolean("fifty_round", false);
        roundFinished = saved.getBoolean("round_finished", false);
        resultSaved = saved.getBoolean("result_saved", false);
        newBestScore = saved.getBoolean("new_best", false);
        newBadges = saved.getString("new_badges", "");
        answered = saved.getBoolean("answered", false);
        hintUsed = saved.getBoolean("hint_used", false);
        fiftyUsedThisQuestion = saved.getBoolean("fifty_question", false);
        selectedAnswer = saved.getString("selected", "");
        pointsSummary = saved.getString("points_summary", "");
        currentChoices = saved.getStringArray("choices");
    }

    private void setupListeners() {
        listChoices.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (!answered) {
                    submitGuess((String) parent.getItemAtPosition(position));
                }
            }
        });

        buttonHint.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                useHint();
            }
        });

        buttonFifty.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                useFiftyFifty();
            }
        });

        buttonNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                goToNextQuestion();
            }
        });
    }

    private int currentClass() {
        return GameData.classOfImage(imageOrder.get(questionNumber));
    }

    // ==================================================================
    // Showing a question
    // ==================================================================

    private void showQuestion() {
        int classIndex = currentClass();
        if (currentChoices == null) {
            currentChoices = GameData.makeChoices(classIndex, difficulty);
        }

        textProgress.setText((practice ? "PRACTICE " : "QUESTION ")
                + (questionNumber + 1) + " OF " + imageOrder.size());
        updateScoreBoard();
        imageQuestion.setImageResource(GameData.IMAGES[imageOrder.get(questionNumber)]);
        showChoices();

        textHint.setText("Hint: " + GameData.HINTS[classIndex]
                + "  (Costs " + HELP_COST + " points if you answer correctly.)");
        textHint.setVisibility(hintUsed ? View.VISIBLE : View.GONE);
        updateHelpButtons();

        answerPanel.setVisibility(answered ? View.GONE : View.VISIBLE);
        resultPanel.setVisibility(answered ? View.VISIBLE : View.GONE);
        buttonNext.setVisibility(answered ? View.VISIBLE : View.GONE);
        prediction = null;
        predictionReady = false;

        if (answered) {
            displayAnswer(false);        // coming back after a rotation: no animation
        } else {
            questionStartTime = System.currentTimeMillis();   // the quick-answer timer starts now
        }
    }

    // R.layout.item_choice is our own row layout (a styled TextView).
    private void showChoices() {
        ArrayAdapter<String> choicesAdapter = new ArrayAdapter<>(
                this, R.layout.item_choice, currentChoices);
        listChoices.setAdapter(choicesAdapter);
    }

    private void updateScoreBoard() {
        textScore.setText("Score " + score);
        textStreak.setText("Streak " + streak);
        textTally.setText("You " + humanCorrect + " : " + aiCorrect + " AI");
        progressQuiz.setMax(imageOrder.size());
        progressQuiz.setProgress(questionNumber + (answered ? 1 : 0));
    }

    private void updateHelpButtons() {
        buttonHint.setText(hintUsed ? "Hint used" : "Hint");
        buttonHint.setEnabled(!hintUsed && !answered);
        buttonFifty.setText(fiftyUsedThisRound ? "50/50 used" : "50/50");
        buttonFifty.setEnabled(!fiftyUsedThisRound && !answered);
    }

    // ==================================================================
    // Help buttons
    // ==================================================================

    private void useHint() {
        if (hintUsed || answered) return;
        hintUsed = true;
        textHint.setText("Hint: " + GameData.HINTS[currentClass()]
                + "  (Costs " + HELP_COST + " points if you answer correctly.)");
        textHint.setVisibility(View.VISIBLE);
        updateHelpButtons();
    }

    // 50/50 removes half of the wrong answers (rounded down). It can be used once per round.
    private void useFiftyFifty() {
        if (fiftyUsedThisRound || answered) return;
        String correct = GameData.CLASSES[currentClass()];
        ArrayList<String> choices = new ArrayList<>(Arrays.asList(currentChoices));
        int toRemove = (choices.size() - 1) / 2;

        // Walk backwards through the list so removing an item does not skip the next one.
        for (int i = choices.size() - 1; i >= 0 && toRemove > 0; i--) {
            if (!choices.get(i).equals(correct)) {
                choices.remove(i);
                toRemove--;
            }
        }
        currentChoices = choices.toArray(new String[0]);
        fiftyUsedThisRound = true;
        fiftyUsedThisQuestion = true;
        showChoices();
        updateHelpButtons();
    }

    // ==================================================================
    // Guessing and scoring
    // ==================================================================

    private void submitGuess(String guess) {
        answered = true;
        selectedAnswer = guess;
        int classIndex = currentClass();
        boolean correct = guess.equals(GameData.CLASSES[classIndex]);

        if (correct) {
            scoreCorrectAnswer();
            if (practice) {
                GameData.removeMissed(this, imageOrder.get(questionNumber));
                practiceCleared++;
            }
        } else {
            streak = 0;
            pointsSummary = "";
            if (!practice) GameData.addMissed(this, imageOrder.get(questionNumber));
        }
        if (!practice) GameData.recordAnswer(this, classIndex, correct);

        updateScoreBoard();
        updateHelpButtons();
        displayAnswer(true);
    }

    private int basePoints() {
        return difficulty == 0 ? 10 : difficulty == 1 ? 15 : 20;
    }

    // Adds up the points for a correct answer and writes a short explanation of them.
    private void scoreCorrectAnswer() {
        streak++;
        bestStreak = Math.max(bestStreak, streak);

        int base = basePoints();
        int helpCost = 0;
        if (hintUsed) helpCost += HELP_COST;
        if (fiftyUsedThisQuestion) helpCost += HELP_COST;
        helpCost = Math.min(helpCost, base);          // points can't go below zero

        int points = base - helpCost;
        StringBuilder details = new StringBuilder(base + " base");
        if (helpCost > 0) details.append(", -").append(helpCost).append(" for help");

        long secondsTaken = (System.currentTimeMillis() - questionStartTime) / 1000;
        if (secondsTaken < QUICK_SECONDS) {
            points += QUICK_BONUS;
            quickCount++;
            details.append(", +").append(QUICK_BONUS).append(" quick answer");
        }
        if (streak >= STREAK_NEEDED) {
            points += STREAK_BONUS;
            details.append(", +").append(STREAK_BONUS).append(" streak (").append(streak).append(" in a row)");
        }

        score += points;
        pointsSummary = "+" + points + " points  (" + details + ")";
    }

    // Shows the green or terracotta result card, the Learn card, and starts the AI prediction.
    // "animate" is false when the screen is only being rebuilt after a rotation.
    private void displayAnswer(boolean animate) {
        int classIndex = currentClass();
        String correct = GameData.CLASSES[classIndex];
        boolean wasCorrect = correct.equals(selectedAnswer);

        textFeedback.setVisibility(View.VISIBLE);
        textLearn.setVisibility(View.VISIBLE);
        buttonNext.setVisibility(View.VISIBLE);
        answerPanel.setVisibility(View.GONE);
        resultPanel.setVisibility(View.VISIBLE);

        if (wasCorrect) {
            String cheer = GameData.CORRECT_CHEERS[questionNumber % GameData.CORRECT_CHEERS.length];
            textFeedback.setText(cheer + " It's a " + correct.toLowerCase() + ".\n" + pointsSummary);
            textFeedback.setBackgroundResource(R.drawable.bg_feedback_correct);
        } else {
            String cheer = GameData.WRONG_CHEERS[questionNumber % GameData.WRONG_CHEERS.length];
            textFeedback.setText(cheer + " You chose " + selectedAnswer + ".\nThe correct answer is " + correct + ".");
            textFeedback.setBackgroundResource(R.drawable.bg_feedback_wrong);
        }

        textLearn.setText("LEARN\n" + GameData.EXPLANATIONS[classIndex]
                + "\n\nDid you know? " + GameData.FUN_FACTS[classIndex]
                + "\n\nThese are general learning cues, not a measured explanation of this prediction.");

        buttonNext.setText(questionNumber == imageOrder.size() - 1 ? "Finish round" : "Next image");

        if (animate) {
            // Animations are small XML files in res/anim.
            imageQuestion.startAnimation(AnimationUtils.loadAnimation(this,
                    wasCorrect ? R.anim.pop : R.anim.shake));
            resultPanel.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up));
        }

        if (!roundFinished) runPrediction();
        else buttonNext.setEnabled(false);
    }

    // ==================================================================
    // The AI's turn (background thread, so the screen never freezes)
    // ==================================================================

    // Model loading and pixel processing run away from the UI thread.
    private void runPrediction() {
        final int index = imageOrder.get(questionNumber);
        final int actual = currentClass();
        final int question = questionNumber;
        textAI.setText("AI is analyzing the image...");
        predictionReady = false;
        buttonNext.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                ImageClassifier.Prediction result = null;
                try (ImageClassifier classifier = new ImageClassifier(QuizActivity.this)) {
                    result = classifier.predict(index, difficulty);
                } catch (RuntimeException | LinkageError error) {
                    android.util.Log.e("CifarAI", "Prediction failed", error);
                }
                final ImageClassifier.Prediction completed = result;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed() || questionNumber != question) return;
                        prediction = completed;
                        predictionReady = true;
                        textAI.setText(completed == null
                                ? "AI unavailable for this image. Your score still counts."
                                : completed.describe(actual));
                        buttonNext.setEnabled(true);
                    }
                });
            }
        }).start();
    }

    // ==================================================================
    // Moving on and finishing
    // ==================================================================

    private void goToNextQuestion() {
        if (!answered || !predictionReady || roundFinished) return;

        // Count this question for you and for the AI.
        if (prediction != null) {
            aiAttempted++;
            if (prediction.category == currentClass()) aiCorrect++;
            if (prediction.cnn) cnnAttempts++;
        }
        if (selectedAnswer.equals(GameData.CLASSES[currentClass()])) humanCorrect++;

        if (questionNumber == imageOrder.size() - 1) {
            roundFinished = true;
            updateScoreBoard();
            finishGame();
        } else {
            questionNumber++;
            answered = false;
            hintUsed = false;
            fiftyUsedThisQuestion = false;
            selectedAnswer = "";
            pointsSummary = "";
            currentChoices = null;
            showQuestion();
        }
    }

    private void finishGame() {
        if (practice) {
            showPracticeSummary();
            return;
        }
        if (!resultSaved) saveRoundResults();
        resultSaved = true;
        showRoundSummary();
    }

    // Saves the score, the record against the AI, and any new badges (only once per round).
    private void saveRoundResults() {
        SharedPreferences prefs = getSharedPreferences(GameData.PREFS, MODE_PRIVATE);
        int previousBest = prefs.getInt(GameData.KEY_BEST, 0);
        newBestScore = score > previousBest;
        prefs.edit().putInt(GameData.KEY_LAST, score)
                .putInt(GameData.KEY_BEST, Math.max(previousBest, score)).apply();

        // The AI record only counts if the AI answered every image.
        boolean aiAnsweredAll = aiAttempted == imageOrder.size();
        if (aiAnsweredAll) GameData.recordVersus(this, humanCorrect, aiCorrect);
        boolean beatAI = aiAnsweredAll && humanCorrect > aiCorrect;

        newBadges = GameData.unlockBadges(this, humanCorrect, imageOrder.size(),
                bestStreak, beatAI, quickCount, difficulty);
    }

    private void showRoundSummary() {
        int total = imageOrder.size();
        StringBuilder message = new StringBuilder();
        if (newBestScore) message.append("New best score.\n");
        message.append("Score: ").append(score).append(" points\n");
        message.append("You: ").append(humanCorrect).append(" of ").append(total).append(" correct\n");
        message.append("AI: ").append(aiCorrect).append(" of ").append(aiAttempted).append(" correct\n");
        message.append("Best streak: ").append(bestStreak)
                .append("   Quick answers: ").append(quickCount).append("\n");
        message.append("Predictions: ").append(cnnAttempts).append(" CNN, ")
                .append(aiAttempted - cnnAttempts).append(" k-NN\n\n");

        if (aiAttempted < total) {
            message.append("Not enough AI results to compare fairly.");
        } else if (humanCorrect > aiCorrect) {
            message.append("You beat the AI this round.");
        } else if (humanCorrect < aiCorrect) {
            message.append("The AI won this round.");
        } else {
            message.append("It's a tie with the AI.");
        }
        message.append("\nAll-time: ").append(GameData.versusText(this));
        if (!newBadges.isEmpty()) {
            message.append("\n\nBadge earned: ").append(newBadges);
        }

        new AlertDialog.Builder(this)
                .setTitle(GameData.roundTitle(humanCorrect, total))
                .setMessage(message.toString())
                .setCancelable(false)
                .setPositiveButton("Back to home", (dialog, which) -> finish())
                .setNeutralButton("Play again", (dialog, which) -> {
                    Intent replay = new Intent(this, QuizActivity.class);
                    replay.putExtra("difficulty", difficulty);
                    startActivity(replay);
                    finish();
                })
                .show();
    }

    private void showPracticeSummary() {
        int total = imageOrder.size();
        String message = "You answered " + humanCorrect + " of " + total + " correctly.\n"
                + practiceCleared + " image(s) were removed from your review list.\n"
                + "Practice rounds do not change your scores, badges, or AI record.";
        new AlertDialog.Builder(this)
                .setTitle("Practice finished")
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton("Done", (dialog, which) -> finish())
                .show();
    }

    // ==================================================================
    // Saving state for rotation
    // ==================================================================

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntegerArrayList("image_order", imageOrder);
        outState.putInt("question", questionNumber);
        outState.putInt("difficulty", difficulty);
        outState.putBoolean("practice", practice);
        outState.putInt("score", score);
        outState.putInt("streak", streak);
        outState.putInt("best_streak", bestStreak);
        outState.putInt("quick_count", quickCount);
        outState.putInt("human_correct", humanCorrect);
        outState.putInt("ai_correct", aiCorrect);
        outState.putInt("ai_attempted", aiAttempted);
        outState.putInt("cnn_attempts", cnnAttempts);
        outState.putInt("practice_cleared", practiceCleared);
        outState.putBoolean("fifty_round", fiftyUsedThisRound);
        outState.putBoolean("round_finished", roundFinished);
        outState.putBoolean("result_saved", resultSaved);
        outState.putBoolean("new_best", newBestScore);
        outState.putString("new_badges", newBadges);
        outState.putBoolean("answered", answered);
        outState.putBoolean("hint_used", hintUsed);
        outState.putBoolean("fifty_question", fiftyUsedThisQuestion);
        outState.putString("selected", selectedAnswer);
        outState.putString("points_summary", pointsSummary);
        outState.putStringArray("choices", currentChoices);
    }
}
