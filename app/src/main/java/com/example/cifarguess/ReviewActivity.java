package com.example.cifarguess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;

// Review screen: revisit images that were answered incorrectly.
public class ReviewActivity extends Activity {

    private ListView listMissed;
    private ImageView imageMissed;
    private TextView textEmpty, textReviewExplanation;
    private Button buttonClear, buttonPractice;
    private ArrayList<Integer> missed;
    private int selectedImage = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        GameData.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);

        listMissed = findViewById(R.id.listMissed);
        imageMissed = findViewById(R.id.imageMissed);
        textEmpty = findViewById(R.id.textEmpty);
        textReviewExplanation = findViewById(R.id.textReviewExplanation);
        buttonClear = findViewById(R.id.buttonClear);
        buttonPractice = findViewById(R.id.buttonPractice);

        if (savedInstanceState != null) {
            selectedImage = savedInstanceState.getInt("selected_image", -1);
        }

        listMissed.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                selectedImage = missed.get(position);
                showSelectedImage();
            }
        });

        // Practice mode: a short quiz that uses only the images in this list.
        buttonPractice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ReviewActivity.this, QuizActivity.class);
                intent.putExtra("practice", true);
                intent.putExtra("difficulty", 1);
                startActivity(intent);
            }
        });

        buttonClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                new AlertDialog.Builder(ReviewActivity.this)
                        .setTitle("Clear the review list?")
                        .setMessage("Your best score will not change.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Clear", (dialog, which) -> {
                            getSharedPreferences(GameData.PREFS, MODE_PRIVATE)
                                    .edit().remove(GameData.KEY_MISSED).apply();
                            selectedImage = -1;
                            loadList();
                        }).show();
            }
        });
    }

    // Reload the list each time we return (for example after a practice round clears some images).
    @Override
    protected void onResume() {
        super.onResume();
        loadList();
    }

    private void loadList() {
        missed = GameData.getMissed(this);
        String[] descriptions = new String[missed.size()];
        for (int i = 0; i < missed.size(); i++) {
            int imageIndex = missed.get(i);
            int classIndex = GameData.classOfImage(imageIndex);
            descriptions[i] = (i + 1) + ".  " + GameData.CLASSES[classIndex]
                    + "  ·  sample " + ((imageIndex % GameData.IMAGES_PER_CLASS) + 1);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, R.layout.item_choice, descriptions);
        listMissed.setAdapter(adapter);
        boolean isEmpty = missed.isEmpty();
        textEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        buttonClear.setEnabled(!isEmpty);
        buttonPractice.setEnabled(!isEmpty);
        if (selectedImage >= 0 && missed.contains(selectedImage)) {
            showSelectedImage();
        } else {
            imageMissed.setVisibility(View.GONE);
            textReviewExplanation.setVisibility(View.GONE);
        }
    }

    private void showSelectedImage() {
        int category = GameData.classOfImage(selectedImage);
        imageMissed.setImageResource(GameData.IMAGES[selectedImage]);
        imageMissed.setContentDescription("Previously missed " + GameData.CLASSES[category] + " image");
        imageMissed.setVisibility(View.VISIBLE);
        textReviewExplanation.setText("CORRECT CATEGORY: " + GameData.CLASSES[category]
                + "\n\n" + GameData.EXPLANATIONS[category]);
        textReviewExplanation.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("selected_image", selectedImage);
    }
}
