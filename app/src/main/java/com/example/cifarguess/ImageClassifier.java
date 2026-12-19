package com.example.cifarguess;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Log;
import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

// Uses the same Bitmap -> ByteBuffer -> Interpreter sequence as the MNIST lesson.
// If the optional CIFAR-10 CNN is not installed, use a small real k-NN classifier.
public class ImageClassifier implements AutoCloseable {
    private final Context context;
    private Interpreter interpreter;
    private String cnnProblem;   // why the CNN is not being used (shown in the AI box)
    private float[][] examples;
    private int[] labels;
    public static final String MODEL = "cifar10.tflite";

    // AI skill level follows the game difficulty (0 = Easy, 1 = Normal, 2 = Hard).
    // Chance that the CNN "slips" and goes with its second choice instead of its best guess.
    // Easy 55%, Normal 30%, Hard 15%. (Lower these numbers to make the AI stronger.)
    private static final float[] SLIP_CHANCE = {0.55f, 0.30f, 0.15f};
    private static final String[] LEVEL_NAMES = {"Easy", "Normal", "Hard"};

    public ImageClassifier(Context context) {
        this.context = context.getApplicationContext();
        try {
            interpreter = new Interpreter(loadModel());
            // Only the documented float RGB input and ten probabilities are supported.
            if (!Arrays.equals(interpreter.getInputTensor(0).shape(), new int[]{1, 32, 32, 3})
                    || !Arrays.equals(interpreter.getOutputTensor(0).shape(), new int[]{1, 10})
                    || interpreter.getInputTensor(0).dataType() != DataType.FLOAT32
                    || interpreter.getOutputTensor(0).dataType() != DataType.FLOAT32) {
                throw new IllegalArgumentException("Wrong CIFAR-10 model shape or type");
            }
        } catch (IOException | RuntimeException | LinkageError e) {
            Log.w("CifarAI", "CNN unavailable; using k-NN", e);
            cnnProblem = e instanceof java.io.FileNotFoundException
                    ? MODEL + " is not in app/src/main/assets (add it, then Clean Project and Run)"
                    : e.getClass().getSimpleName() + ": " + e.getMessage();
            close();
        }
    }

    private MappedByteBuffer loadModel() throws IOException {
        try (AssetFileDescriptor file = context.getAssets().openFd(MODEL);
             FileInputStream input = new FileInputStream(file.getFileDescriptor())) {
            return input.getChannel().map(FileChannel.MapMode.READ_ONLY,
                    file.getStartOffset(), file.getDeclaredLength());
        }
    }

    // Load the actual pixels shown in the game, not the known answer.
    private Bitmap bitmap(int index, int size) {
        Bitmap original = BitmapFactory.decodeResource(context.getResources(), GameData.IMAGES[index]);
        if (original == null) throw new IllegalStateException("Cannot decode image");
        Bitmap scaled = Bitmap.createScaledBitmap(original, size, size, true);
        if (scaled != original) original.recycle();
        return scaled;
    }

    private float[] pixels(int index, int size, float divisor) {
        Bitmap image = bitmap(index, size);
        float[] rgb = new float[size * size * 3];
        int i = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int color = image.getPixel(x, y);
                rgb[i++] = Color.red(color) / divisor;
                rgb[i++] = Color.green(color) / divisor;
                rgb[i++] = Color.blue(color) / divisor;
            }
        }
        image.recycle();
        return rgb;
    }

    public Prediction predict(int index, int difficulty) {
        if (interpreter != null) {
            try {
                // MLCommons float model expects raw RGB values in [0,255].
                ByteBuffer input = ByteBuffer.allocateDirect(32 * 32 * 3 * 4);
                input.order(ByteOrder.nativeOrder());
                for (float value : pixels(index, 32, 1f)) input.putFloat(value);
                input.rewind();
                float[][] output = new float[1][10];
                interpreter.run(input, output);
                float sum = 0;
                for (float score : output[0]) {
                    if (!Float.isFinite(score) || score < 0 || score > 1.001f) {
                        throw new IllegalStateException("Model output is not probabilities");
                    }
                    sum += score;
                }
                if (Math.abs(sum - 1f) > 0.02f) throw new IllegalStateException("Invalid probability sum");
                return applySkillLevel(new Prediction(output[0], true), index, difficulty);
            } catch (RuntimeException | LinkageError e) {
                Log.w("CifarAI", "CNN inference failed; using k-NN", e);
                cnnProblem = "inference failed: " + e.getMessage();
                close();
            }
        }
        // Real supervised learning: 8x8 RGB features, 5 nearest labeled examples.
        // The current image is excluded from the reference set.
        if (examples == null) {
            examples = new float[GameData.IMAGES.length][];
            labels = new int[examples.length];
            for (int i = 0; i < examples.length; i++) {
                examples[i] = pixels(i, 8, 255f);
                labels[i] = GameData.classOfImage(i);
            }
        }
        Prediction fallback = new Prediction(NearestNeighbors.predict(examples[index], examples, labels, index), false);
        fallback.note = cnnProblem;
        return fallback;
    }

    // Lowers the AI's strength on Easy and Normal. It only ever turns a right answer into
    // the AI's own second choice, so it can make the AI worse but never better.
    // The random numbers are seeded by image and difficulty, so the same image gets the same
    // result again (for example after the phone is rotated).
    private Prediction applySkillLevel(Prediction best, int index, int difficulty) {
        if (difficulty < 0 || difficulty >= SLIP_CHANCE.length) return best;
        boolean slips = best.category == GameData.classOfImage(index)
                && new Random(index * 7919L + difficulty).nextFloat() < SLIP_CHANCE[difficulty];
        int category = best.category;
        if (slips) {
            float[] remaining = best.scores.clone();
            remaining[best.category] = -1;
            category = NearestNeighbors.best(remaining);   // second choice
        }
        return new Prediction(best.scores, true, category, difficulty);
    }

    @Override public void close() {
        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }

    public static class Prediction {
        public final float[] scores;
        public final int category;
        public final boolean cnn;
        public final int level;   // difficulty the AI played at, or -1 when not used
        public String note;       // why the CNN was not used, or null

        public Prediction(float[] scores, boolean cnn) {
            this(scores, cnn, NearestNeighbors.best(scores), -1);
        }

        public Prediction(float[] scores, boolean cnn, int category, int level) {
            this.scores = scores;
            this.category = category;
            this.cnn = cnn;
            this.level = level;
        }

        public String describe(int actual) {
            StringBuilder result = new StringBuilder(cnn ? "CNN prediction: " : "k-NN prediction: ");
            result.append(GameData.CLASSES[category]);
            result.append(String.format(Locale.US, " (%s %.0f%%)", cnn ? "confidence" : "vote share", scores[category] * 100));
            result.append(category == actual ? "\nAI got it right!" : "\nAI got it wrong. Models can make mistakes.");
            if (level >= 0 && level < LEVEL_NAMES.length) {
                result.append("\nAI level: ").append(LEVEL_NAMES[level]);
                result.append(level == 2 ? ". Strongest level, but it still slips sometimes."
                        : ". It sometimes goes with its second choice.");
            }
            result.append("\nTop 3: ");
            float[] remaining = scores.clone();
            for (int i = 0; i < 3; i++) {
                int next = NearestNeighbors.best(remaining);
                if (i > 0) result.append(" • ");
                result.append(GameData.CLASSES[next]).append(String.format(Locale.US, " %.0f%%", scores[next] * 100));
                remaining[next] = -1;
            }
            if (!cnn && note != null) result.append("\nCNN not used: ").append(note);
            if (!cnn) result.append("\nSmall demo model: votes from 5 of 69 other slide images; not calibrated confidence.");
            return result.toString();
        }
    }
}
