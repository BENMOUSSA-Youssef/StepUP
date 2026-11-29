/*
 * Projet : Step Up
 * Fichier : HomeActivity.java
 * Description : Tableau de bord principal sombre Material Design 3 (Strava-like)
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class HomeActivity extends BaseActivity {

    private static final String TAG = "StepUp_Home";

    private TextView tvGreeting;
    private TextView tvDate;
    private TextView tvAvatarInitial;
    private TextView tvSteps;
    private TextView tvStepsGoal;
    private TextView tvDistance;
    private TextView tvCalories;
    private TextView tvPercent;
    private GradientRingView ringSteps;
    private BottomNavigationView bottomNav;

    // Activité récente
    private MaterialCardView cardRecentActivity;
    private ImageView ivRecentSportIcon;
    private TextView tvRecentSportTitle;
    private TextView tvRecentSportDetails;
    private TextView tvRecentSportDate;

    // Résumé d'une séance terminée, affiché dans onResume()
    private String pendingSummary = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvDate = findViewById(R.id.tvDate);
        tvAvatarInitial = findViewById(R.id.tvAvatarInitial);
        tvSteps = findViewById(R.id.tvSteps);
        tvStepsGoal = findViewById(R.id.tvStepsGoal);
        tvDistance = findViewById(R.id.tvDistance);
        tvCalories = findViewById(R.id.tvCalories);
        tvPercent = findViewById(R.id.tvPercent);
        ringSteps = findViewById(R.id.ringSteps);

        cardRecentActivity = findViewById(R.id.cardRecentActivity);
        ivRecentSportIcon = findViewById(R.id.ivRecentSportIcon);
        tvRecentSportTitle = findViewById(R.id.tvRecentSportTitle);
        tvRecentSportDetails = findViewById(R.id.tvRecentSportDetails);
        tvRecentSportDate = findViewById(R.id.tvRecentSportDate);

        MaterialButton btnStart = findViewById(R.id.btnStartWorkout);
        bottomNav = findViewById(R.id.bottomNav);

        if (savedInstanceState == null) {
            handleIntent(getIntent());
        }

        // Clic sur l'avatar -> Profil
        findViewById(R.id.layoutAvatar).setOnClickListener(v -> openProfile());

        // Clic sur Tendance -> Statistiques
        findViewById(R.id.cardTrend).setOnClickListener(v -> {
            Intent intent = new Intent(this, StatsActivity.class);
            startActivity(intent);
        });

        // Clic sur Activité Récente ou Voir tout -> Historique
        View.OnClickListener openHistoryListener = v -> {
            Intent intent = new Intent(this, HistoryActivity.class);
            startActivity(intent);
        };
        findViewById(R.id.tvSeeAll).setOnClickListener(openHistoryListener);
        cardRecentActivity.setOnClickListener(openHistoryListener);

        // Bouton Démarrer une activité -> Ouvre le sélecteur de sport avec les cartes photos
        btnStart.setOnClickListener(v -> {
            Intent intent = new Intent(this, SportPickerActivity.class);
            startActivity(intent);
        });

        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        bottomNav.setSelectedItemId(R.id.nav_home);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                return true;
            } else if (id == R.id.nav_stats) {
                Intent intent = new Intent(this, StatsActivity.class);
                startActivity(intent);
                return false;
            } else if (id == R.id.nav_history) {
                Intent intent = new Intent(this, HistoryActivity.class);
                startActivity(intent);
                return false;
            } else if (id == R.id.nav_profile) {
                Intent intent = new Intent(this, ProfileActivity.class);
                startActivity(intent);
                return false;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav != null) {
            bottomNav.getMenu().findItem(R.id.nav_home).setChecked(true);
        }
        updateUI();
        if (pendingSummary != null) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.workout_done_title)
                    .setMessage(pendingSummary)
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
            pendingSummary = null;
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        DataStore.age = intent.getIntExtra(DataStore.EXTRA_AGE, DataStore.age);
        DataStore.heightCm = intent.getIntExtra(DataStore.EXTRA_HEIGHT, DataStore.heightCm);
        DataStore.weightKg = intent.getIntExtra(DataStore.EXTRA_WEIGHT, DataStore.weightKg);
        DataStore.isMale = intent.getBooleanExtra(DataStore.EXTRA_IS_MALE, DataStore.isMale);
        DataStore.activityLevel = intent.getIntExtra(DataStore.EXTRA_ACTIVITY_LEVEL, DataStore.activityLevel);
        DataStore.goal = intent.getIntExtra(DataStore.EXTRA_GOAL, DataStore.goal);

        if (intent.hasExtra(DataStore.EXTRA_DURATION)) {
            int duration = intent.getIntExtra(DataStore.EXTRA_DURATION, 0);
            int steps = intent.getIntExtra(DataStore.EXTRA_STEPS, 0);
            double km = intent.getDoubleExtra(DataStore.EXTRA_DISTANCE, 0);
            int kcal = intent.getIntExtra(DataStore.EXTRA_CALORIES, 0);
            double speed = intent.getDoubleExtra(DataStore.EXTRA_SPEED, 0);
            pendingSummary = getString(R.string.workout_done_msg,
                    DataStore.formatDuration(duration), km, speed, kcal, steps);
            intent.removeExtra(DataStore.EXTRA_DURATION);
        }
    }

    private void updateUI() {
        DayRecord today = DataStore.getTodayRecord();
        int steps = today.getSteps();
        int goal = Math.max(1, DataStore.goal);
        int percent = Math.min(100, steps * 100 / goal);

        String name = (DataStore.currentName != null && !DataStore.currentName.isEmpty())
                ? DataStore.currentName : "Sportif";
        tvGreeting.setText(getString(R.string.hello, name) + " 👋");

        // Initiale pour l'avatar
        String initial = name.substring(0, 1).toUpperCase();
        tvAvatarInitial.setText(initial);

        tvSteps.setText(String.format("%,d", steps).replace(',', ' '));
        tvStepsGoal.setText(getString(R.string.goal_of, goal));
        tvDistance.setText(getString(R.string.unit_km, today.getDistanceKm()));
        tvCalories.setText(getString(R.string.unit_kcal, today.getCalories()));
        tvPercent.setText(getString(R.string.unit_percent, percent));

        ringSteps.setProgress(percent);

        // Mise à jour de l'activité récente
        if (DataStore.workouts.isEmpty()) {
            tvRecentSportTitle.setText(R.string.no_workout);
            tvRecentSportDetails.setText(R.string.sport_picker_subtitle);
            tvRecentSportDate.setText("");
            ivRecentSportIcon.setImageResource(R.drawable.ic_sport_run);
        } else {
            Workout last = DataStore.workouts.get(0);
            String[] types = getResources().getStringArray(R.array.workout_types);
            int t = last.getType();
            String typeName = (t >= 0 && t < types.length) ? types[t] : types[0];

            tvRecentSportTitle.setText(typeName);
            tvRecentSportDetails.setText(String.format("%.2f km • %s • %d kcal",
                    last.getDistanceKm(),
                    DataStore.formatDuration(last.getDurationSeconds()),
                    last.getCalories()));
            tvRecentSportDate.setText(last.getDate());

            // Icône selon le sport
            if (t == FitnessCalculator.TYPE_RUN) {
                ivRecentSportIcon.setImageResource(R.drawable.ic_sport_run);
            } else if (t == FitnessCalculator.TYPE_BIKE) {
                ivRecentSportIcon.setImageResource(R.drawable.ic_sport_bike);
            } else if (t == FitnessCalculator.TYPE_TREADMILL) {
                ivRecentSportIcon.setImageResource(R.drawable.ic_sport_treadmill);
            } else {
                ivRecentSportIcon.setImageResource(R.drawable.ic_sport_walk);
            }
        }
    }
}
