/*
 * Projet : Step Up
 * Fichier : HomeActivity.java
 * Description : Tableau de bord (pas, distance, calories, progression) + cycle de vie observé dans Logcat
 * Responsable(s) :
 * - HAJIB Yassine
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

public class HomeActivity extends BaseActivity {

    // Filtrer Logcat avec ce tag pour suivre le cycle de vie
    private static final String TAG = "StepUp_Lifecycle";

    private TextView tvGreeting;
    private TextView tvDate;
    private TextView tvSteps;
    private TextView tvStepsGoal;
    private TextView tvDistance;
    private TextView tvCalories;
    private TextView tvPercent;
    private TextView tvLastWorkout;
    private ProgressBar progressSteps;
    private Spinner spinnerType;

    // Résumé d'une séance terminée, affiché dans onResume()
    private String pendingSummary = null;

    // ---------------------------------------------------------------
    // Cycle de vie
    // ---------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        Log.d(TAG, "HomeActivity : onCreate (savedInstanceState = "
                + (savedInstanceState == null ? "null" : "non null") + ")");

        tvGreeting = findViewById(R.id.tvGreeting);
        tvDate = findViewById(R.id.tvDate);
        tvSteps = findViewById(R.id.tvSteps);
        tvStepsGoal = findViewById(R.id.tvStepsGoal);
        tvDistance = findViewById(R.id.tvDistance);
        tvCalories = findViewById(R.id.tvCalories);
        tvPercent = findViewById(R.id.tvPercent);
        tvLastWorkout = findViewById(R.id.tvLastWorkout);
        progressSteps = findViewById(R.id.progressSteps);
        spinnerType = findViewById(R.id.spinnerType);
        ImageView ivProfile = findViewById(R.id.ivProfile);
        Button btnStart = findViewById(R.id.btnStartWorkout);
        Button btnStats = findViewById(R.id.btnTabStats);
        Button btnGoals = findViewById(R.id.btnTabGoals);
        Button btnHistory = findViewById(R.id.btnTabHistory);

        // Spinner + ArrayAdapter (types de séance)
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.workout_types, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(adapter);

        // Ne pas retraiter l'Intent après une rotation de l'écran
        if (savedInstanceState == null) {
            handleIntent(getIntent());
        }

        ivProfile.setOnClickListener(v -> openProfile());

        btnStart.setOnClickListener(v -> {
            Intent intent = new Intent(this, WorkoutActivity.class);
            intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
            intent.putExtra(DataStore.EXTRA_TYPE, spinnerType.getSelectedItemPosition());
            startActivity(intent);
        });

        btnStats.setOnClickListener(v -> {
            Intent intent = new Intent(this, StatsActivity.class);
            intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
            intent.putExtra(DataStore.EXTRA_PERIOD, "week");
            startActivity(intent);
        });

        btnGoals.setOnClickListener(v -> openGoals());
        btnHistory.setOnClickListener(v -> openHistory());
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "HomeActivity : onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "HomeActivity : onResume");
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
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "HomeActivity : onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "HomeActivity : onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "HomeActivity : onDestroy (isChangingConfigurations = "
                + isChangingConfigurations() + ")");
    }

    // ---------------------------------------------------------------
    // Données reçues par Intent
    // ---------------------------------------------------------------

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Log.d(TAG, "HomeActivity : onNewIntent");
        setIntent(intent);
        handleIntent(intent);
    }

    /** Applique les données envoyées par Profile, Goals ou Workout. */
    private void handleIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        // Profil (ProfileActivity)
        DataStore.age = intent.getIntExtra(DataStore.EXTRA_AGE, DataStore.age);
        DataStore.heightCm = intent.getIntExtra(DataStore.EXTRA_HEIGHT, DataStore.heightCm);
        DataStore.weightKg = intent.getIntExtra(DataStore.EXTRA_WEIGHT, DataStore.weightKg);
        DataStore.isMale = intent.getBooleanExtra(DataStore.EXTRA_IS_MALE, DataStore.isMale);
        DataStore.activityLevel = intent.getIntExtra(DataStore.EXTRA_ACTIVITY_LEVEL, DataStore.activityLevel);

        // Objectif (GoalsActivity)
        DataStore.goal = intent.getIntExtra(DataStore.EXTRA_GOAL, DataStore.goal);

        // Résumé de séance (WorkoutActivity)
        if (intent.hasExtra(DataStore.EXTRA_DURATION)) {
            int duration = intent.getIntExtra(DataStore.EXTRA_DURATION, 0);
            int steps = intent.getIntExtra(DataStore.EXTRA_STEPS, 0);
            double km = intent.getDoubleExtra(DataStore.EXTRA_DISTANCE, 0);
            int kcal = intent.getIntExtra(DataStore.EXTRA_CALORIES, 0);
            double speed = intent.getDoubleExtra(DataStore.EXTRA_SPEED, 0);
            pendingSummary = getString(R.string.workout_done_msg,
                    DataStore.formatDuration(duration), km, speed, kcal, steps);
            // Évite d'afficher à nouveau le résumé si l'activité est recréée
            intent.removeExtra(DataStore.EXTRA_DURATION);
        }
    }

    // ---------------------------------------------------------------
    // Affichage
    // ---------------------------------------------------------------

    private void updateUI() {
        DayRecord today = DataStore.getTodayRecord();
        int steps = today.getSteps();
        int goal = DataStore.goal;
        int percent = Math.min(100, steps * 100 / Math.max(goal, 1));

        tvGreeting.setText(getString(R.string.hello, DataStore.currentName));
        tvDate.setText(getString(R.string.today_date, DataStore.todayString()));
        tvSteps.setText(String.valueOf(steps));
        tvStepsGoal.setText(getString(R.string.goal_of, goal));
        tvDistance.setText(getString(R.string.unit_km, today.getDistanceKm()));
        tvCalories.setText(getString(R.string.unit_kcal, today.getCalories()));
        tvPercent.setText(getString(R.string.unit_percent, percent));
        progressSteps.setProgress(percent);

        if (DataStore.workouts.isEmpty()) {
            tvLastWorkout.setText(R.string.no_workout);
        } else {
            Workout last = DataStore.workouts.get(0);
            String[] types = getResources().getStringArray(R.array.workout_types);
            String typeName = (last.getType() >= 0 && last.getType() < types.length)
                    ? types[last.getType()] : types[0];
            tvLastWorkout.setText(getString(R.string.last_workout,
                    typeName + " – " + last.getDate()));
        }
    }
}
