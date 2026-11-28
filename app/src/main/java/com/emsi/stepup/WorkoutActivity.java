/*
 * Projet : Step Up
 * Fichier : WorkoutActivity.java
 * Description : Enregistrement d'une séance (chronomètre, pas, distance, calories simulés)
 * Responsable(s) :
 * - HAJIB Yassine
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class WorkoutActivity extends AppCompatActivity {

    private static final String KEY_ELAPSED = "elapsed";
    private static final String KEY_RUNNING = "running";
    private static final String KEY_STARTED = "started";

    private TextView tvTimer;
    private TextView tvSteps;
    private TextView tvDistance;
    private TextView tvCalories;
    private Button btnToggle;
    private Button btnFinish;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int type = 0;
    private int elapsed = 0;
    private boolean running = false;
    private boolean started = false;

    // Tâche exécutée chaque seconde
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (running) {
                elapsed++;
                refresh();
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workout);

        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
        }

        TextView tvType = findViewById(R.id.tvWorkoutType);
        tvTimer = findViewById(R.id.tvTimer);
        tvSteps = findViewById(R.id.tvSteps);
        tvDistance = findViewById(R.id.tvDistance);
        tvCalories = findViewById(R.id.tvCalories);
        btnToggle = findViewById(R.id.btnToggle);
        btnFinish = findViewById(R.id.btnFinish);

        // Type d'activité reçu par Intent
        type = getIntent().getIntExtra(DataStore.EXTRA_TYPE, 0);
        String typeName = getResources().getStringArray(R.array.workout_types)[type];
        tvType.setText(getString(R.string.workout_type_label, typeName));

        // Restauration de l'état après une rotation de l'écran
        if (savedInstanceState != null) {
            elapsed = savedInstanceState.getInt(KEY_ELAPSED, 0);
            running = savedInstanceState.getBoolean(KEY_RUNNING, false);
            started = savedInstanceState.getBoolean(KEY_STARTED, false);
            if (running) {
                handler.postDelayed(ticker, 1000);
            }
        }

        btnToggle.setOnClickListener(v -> toggle());
        btnFinish.setOnClickListener(v -> confirmFinish());
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ELAPSED, elapsed);
        outState.putBoolean(KEY_RUNNING, running);
        outState.putBoolean(KEY_STARTED, started);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
    }

    // ---------------------------------------------------------------

    private void toggle() {
        if (running) {
            running = false;
            handler.removeCallbacks(ticker);
        } else {
            running = true;
            started = true;
            handler.postDelayed(ticker, 1000);
        }
        refresh();
    }

    private void reset() {
        running = false;
        started = false;
        elapsed = 0;
        handler.removeCallbacks(ticker);
        refresh();
    }

    /** Recalcule et affiche toutes les valeurs à partir du temps écoulé. */
    private void refresh() {
        int steps = (int) (elapsed * DataStore.STEPS_PER_SEC[type]);
        double km = DataStore.SPEED_KMH[type] * elapsed / 3600.0;
        int kcal = (int) Math.round(DataStore.weightKg * km * DataStore.KCAL_PER_KG_KM[type]);

        tvTimer.setText(DataStore.formatDuration(elapsed));
        tvSteps.setText(String.valueOf(steps));
        tvDistance.setText(getString(R.string.unit_km, km));
        tvCalories.setText(getString(R.string.unit_kcal, kcal));

        if (running) {
            btnToggle.setText(R.string.btn_pause);
        } else if (started) {
            btnToggle.setText(R.string.btn_resume);
        } else {
            btnToggle.setText(R.string.btn_start);
        }
    }

    private void confirmFinish() {
        if (elapsed == 0) {
            Toast.makeText(this, R.string.toast_empty_workout, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_finish_title)
                .setMessage(R.string.confirm_finish_msg)
                .setPositiveButton(R.string.btn_yes, (dialog, which) -> finishWorkout())
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }

    private void finishWorkout() {
        running = false;
        handler.removeCallbacks(ticker);

        int steps = (int) (elapsed * DataStore.STEPS_PER_SEC[type]);
        Workout workout = DataStore.createWorkout(type, elapsed, steps, DataStore.nowString());
        DataStore.addWorkout(workout);

        // Retour à l'accueil avec le résumé de la séance
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DataStore.EXTRA_DURATION, workout.getDurationSec());
        intent.putExtra(DataStore.EXTRA_STEPS, workout.getSteps());
        intent.putExtra(DataStore.EXTRA_DISTANCE, workout.getDistanceKm());
        intent.putExtra(DataStore.EXTRA_CALORIES, workout.getCalories());
        startActivity(intent);
        finish();
    }

    // ---------------------------------------------------------------
    // Options Menu
    // ---------------------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_workout, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_reset) {
            reset();
            return true;
        } else if (id == R.id.action_help) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.help_title)
                    .setMessage(R.string.help_msg)
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
