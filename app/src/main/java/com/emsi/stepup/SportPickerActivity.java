/*
 * Projet : Step Up
 * Fichier : SportPickerActivity.java
 * Description : Écran de sélection du sport fidèle à la maquette StepUp
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class SportPickerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sport_picker);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.cardSportRun).setOnClickListener(v -> startWorkout(FitnessCalculator.TYPE_RUN));
        findViewById(R.id.cardSportBike).setOnClickListener(v -> startWorkout(FitnessCalculator.TYPE_BIKE));
        findViewById(R.id.cardSportTreadmill).setOnClickListener(v -> startWorkout(FitnessCalculator.TYPE_TREADMILL));
        findViewById(R.id.cardSportWalk).setOnClickListener(v -> startWorkout(FitnessCalculator.TYPE_WALK));
    }

    private void startWorkout(int sportType) {
        Intent intent = new Intent(this, WorkoutActivity.class);
        intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
        intent.putExtra(DataStore.EXTRA_TYPE, sportType);
        startActivity(intent);
        finish();
    }
}
