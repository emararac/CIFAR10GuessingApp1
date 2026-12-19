package com.example.cifarguess;

// A small supervised image classifier. No Android dependencies in this class.
public class NearestNeighbors {
    public static final int K = 5;

    // Compare the query to labeled examples, leaving out the query itself.
    public static float[] predict(float[] query, float[][] examples, int[] labels, int excluded) {
        float[] distances = new float[examples.length];
        for (int i = 0; i < examples.length; i++) {
            float distance = 0;
            for (int j = 0; j < query.length; j++) {
                float difference = query[j] - examples[i][j];
                distance += difference * difference;
            }
            distances[i] = i == excluded ? Float.POSITIVE_INFINITY : distance;
        }
        float[] votes = new float[10];
        for (int n = 0; n < K; n++) {
            int nearest = -1;
            for (int i = 0; i < distances.length; i++) {
                if (Float.isFinite(distances[i]) && (nearest < 0 || distances[i] < distances[nearest])) {
                    nearest = i;
                }
            }
            if (nearest < 0) throw new IllegalArgumentException("Not enough examples");
            votes[labels[nearest]] += 1f / K;
            distances[nearest] = Float.POSITIVE_INFINITY;
        }
        return votes;
    }

    public static int best(float[] scores) {
        int best = 0;
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > scores[best]) best = i;
        }
        return best;
    }
}
