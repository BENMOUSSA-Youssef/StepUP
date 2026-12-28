/*
 * Projet : Step Up
 * Fichier : WorkoutActivity.java
 * Description : Enregistrement d'une séance sportive (GPS réel en extérieur, mode double pour tapis roulant,
 *               calcul physiologique des calories selon le profil corporel), connecté à WorkoutService
 *               pour fonctionner même écran éteint.
 * Responsable(s) :
 * - HAJIB Yassine
 */
package com.emsi.stepup;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkoutActivity extends AppCompatActivity implements WorkoutService.StateListener {

    private TextView tvType;
    private TextView tvTrackingStatus;
    private TextView tvTimer;
    private TextView tvSteps;
    private TextView tvDistance;
    private TextView tvCalories;
    private TextView tvSpeed;
    private TextView tvPace;
    private TextView tvInclineDisplay;
    private TextView tvRoutePoints;
    private TextView tvTreadmillSpeed;
    private TextView tvTreadmillIncline;
    private TextView tvTreadmillCurrentMode;
    private View layoutRouteCard;
    private View layoutTreadmill;
    private LinearLayout rowTreadmillSpeed;
    private RouteMapView routeMapView;
    private FloatingActionButton btnToggle;

    private int type = FitnessCalculator.TYPE_WALK;
    private boolean gpsPermissionDenied = false;
    private boolean initialPromptShown = false;

    private WorkoutService workoutService;
    private boolean isBound = false;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            WorkoutService.LocalBinder binder = (WorkoutService.LocalBinder) service;
            workoutService = binder.getService();
            isBound = true;
            workoutService.configureIfIdle(type);
            type = workoutService.getType();
            updateSportTitle();
            workoutService.setStateListener(WorkoutActivity.this);

            if (!workoutService.isTreadmill()
                    && workoutService.hasLocationPermission()
                    && !workoutService.isDemoSimulation()) {
                workoutService.startLocationUpdates();
            }

            if (!initialPromptShown && !workoutService.isStarted() && workoutService.getElapsed() == 0) {
                initialPromptShown = true;
                if (workoutService.isTreadmill()) {
                    askTreadmillPhonePosition();
                } else {
                    String[] types = getResources().getStringArray(R.array.workout_types);
                    String typeName = (type >= 0 && type < types.length) ? types[type] : types[0];
                    ensureLocationAccess(typeName);
                }
            }

            configureModeVisibility();
            refresh();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
            workoutService = null;
        }
    };

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarse = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    gpsPermissionDenied = false;
                    if (workoutService != null) {
                        workoutService.startLocationUpdates();
                    }
                } else {
                    gpsPermissionDenied = true;
                }
                refresh();
            });

    private final ActivityResultLauncher<String> activityRecPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (Boolean.TRUE.equals(granted) && workoutService != null) {
                    workoutService.startStepSensors();
                }
                refresh();
            });

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // La notification est optionnelle pour le suivi, on rafraîchit simplement
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);
        setContentView(R.layout.activity_workout);

        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
        }

        tvType = findViewById(R.id.tvWorkoutType);
        tvTrackingStatus = findViewById(R.id.tvTrackingStatus);
        tvTimer = findViewById(R.id.tvTimer);
        tvSteps = findViewById(R.id.tvSteps);
        tvDistance = findViewById(R.id.tvDistance);
        tvCalories = findViewById(R.id.tvCalories);
        tvSpeed = findViewById(R.id.tvSpeed);
        tvPace = findViewById(R.id.tvPace);
        tvInclineDisplay = findViewById(R.id.tvInclineDisplay);
        tvRoutePoints = findViewById(R.id.tvRoutePoints);
        tvTreadmillSpeed = findViewById(R.id.tvTreadmillSpeed);
        tvTreadmillIncline = findViewById(R.id.tvTreadmillIncline);
        tvTreadmillCurrentMode = findViewById(R.id.tvTreadmillCurrentMode);
        layoutRouteCard = findViewById(R.id.layoutRouteCard);
        layoutTreadmill = findViewById(R.id.layoutTreadmill);
        rowTreadmillSpeed = findViewById(R.id.rowTreadmillSpeed);
        routeMapView = findViewById(R.id.routeMapView);
        btnToggle = findViewById(R.id.btnToggle);
        View btnFinish = findViewById(R.id.btnFinish);

        type = getIntent().getIntExtra(DataStore.EXTRA_TYPE, FitnessCalculator.TYPE_WALK);
        updateSportTitle();

        if (savedInstanceState != null) {
            initialPromptShown = true;
        }

        configureModeVisibility();
        setupTreadmillControls();

        tvTrackingStatus.setOnClickListener(v -> {
            if (!isTreadmill()) {
                if (!hasLocationPermission()) {
                    if (gpsPermissionDenied && !ActivityCompat.shouldShowRequestPermissionRationale(
                            this, Manifest.permission.ACCESS_FINE_LOCATION)) {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", getPackageName(), null));
                        startActivity(intent);
                    } else {
                        requestLocationPermissions();
                    }
                } else if (!isLocationProviderEnabled()) {
                    startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                }
            } else {
                askTreadmillPhonePosition();
            }
        });

        btnToggle.setOnClickListener(v -> toggle());
        btnFinish.setOnClickListener(v -> confirmFinish());
        refresh();
    }

    @Override
    protected void onStart() {
        super.onStart();
        Intent serviceIntent = new Intent(this, WorkoutService.class);
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (workoutService != null) {
            if (!workoutService.isTreadmill()
                    && workoutService.hasLocationPermission()
                    && !workoutService.isDemoSimulation()) {
                workoutService.startLocationUpdates();
            }
            if (workoutService.isTreadmill()
                    && workoutService.getTrackingMode() == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
                workoutService.startStepSensors();
            }
        }
        refresh();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (isBound && workoutService != null) {
            workoutService.setStateListener(null);
            unbindService(serviceConnection);
            isBound = false;
        }
    }

    @Override
    public void onWorkoutStateChanged() {
        runOnUiThread(this::refresh);
    }

    private void updateSportTitle() {
        String[] types = getResources().getStringArray(R.array.workout_types);
        String typeName = (type >= 0 && type < types.length) ? types[type] : types[0];
        tvType.setText(getString(R.string.workout_type_label, typeName));
    }

    // ---------------------------------------------------------------
    // Configuration sport / permissions
    // ---------------------------------------------------------------

    private boolean isTreadmill() {
        return workoutService != null
                ? workoutService.isTreadmill()
                : (type == FitnessCalculator.TYPE_TREADMILL);
    }

    private void configureModeVisibility() {
        if (isTreadmill()) {
            layoutRouteCard.setVisibility(View.GONE);
            layoutTreadmill.setVisibility(View.VISIBLE);
            rowTreadmillSpeed.setVisibility(View.VISIBLE);
        } else {
            layoutRouteCard.setVisibility(View.VISIBLE);
            layoutTreadmill.setVisibility(View.GONE);
        }
    }

    private void setupTreadmillControls() {
        findViewById(R.id.btnSpeedMinus).setOnClickListener(v -> {
            if (workoutService != null) {
                workoutService.adjustTreadmillSpeed(-0.5);
            }
        });
        findViewById(R.id.btnSpeedPlus).setOnClickListener(v -> {
            if (workoutService != null) {
                workoutService.adjustTreadmillSpeed(0.5);
            }
        });
        findViewById(R.id.btnInclineMinus).setOnClickListener(v -> {
            if (workoutService != null) {
                workoutService.adjustIncline(-1.0);
            }
        });
        findViewById(R.id.btnInclinePlus).setOnClickListener(v -> {
            if (workoutService != null) {
                workoutService.adjustIncline(1.0);
            }
        });
        findViewById(R.id.btnTreadmillMode).setOnClickListener(v -> askTreadmillPhonePosition());
    }

    private void askTreadmillPhonePosition() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_treadmill_position, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        RadioButton rbPhoneOnMe = dialogView.findViewById(R.id.rbPhoneOnMe);
        RadioButton rbPhoneOnMachine = dialogView.findViewById(R.id.rbPhoneOnMachine);
        View cardOnMe = dialogView.findViewById(R.id.cardOptionOnMe);
        View cardOnMachine = dialogView.findViewById(R.id.cardOptionOnMachine);

        int currentMode = workoutService != null
                ? workoutService.getTrackingMode()
                : FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE;

        if (currentMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
            rbPhoneOnMe.setChecked(true);
            rbPhoneOnMachine.setChecked(false);
        } else {
            rbPhoneOnMachine.setChecked(true);
            rbPhoneOnMe.setChecked(false);
        }

        cardOnMe.setOnClickListener(v -> {
            rbPhoneOnMe.setChecked(true);
            rbPhoneOnMachine.setChecked(false);
        });
        cardOnMachine.setOnClickListener(v -> {
            rbPhoneOnMachine.setChecked(true);
            rbPhoneOnMe.setChecked(false);
        });
        rbPhoneOnMe.setOnCheckedChangeListener((btn, checked) -> {
            if (checked) rbPhoneOnMachine.setChecked(false);
        });
        rbPhoneOnMachine.setOnCheckedChangeListener((btn, checked) -> {
            if (checked) rbPhoneOnMe.setChecked(false);
        });

        dialogView.findViewById(R.id.btnCancelPosition).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnConfirmPosition).setOnClickListener(v -> {
            if (rbPhoneOnMe.isChecked()) {
                if (workoutService != null) {
                    workoutService.setTrackingMode(FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER);
                }
                ensureActivityRecognitionAndStartSensors();
            } else {
                if (workoutService != null) {
                    workoutService.setTrackingMode(FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE);
                }
            }
            configureModeVisibility();
            refresh();
            dialog.dismiss();
        });

        dialog.show();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void ensureLocationAccess(String sportName) {
        if (hasLocationPermission()) {
            if (workoutService != null) {
                workoutService.startLocationUpdates();
            }
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.gps_permission_title)
                .setMessage(getString(R.string.gps_permission_msg, sportName))
                .setPositiveButton(R.string.btn_grant_location, (d, w) -> requestLocationPermissions())
                .setNegativeButton(R.string.btn_cancel, (d, w) -> {
                    gpsPermissionDenied = true;
                    refresh();
                })
                .show();
    }

    private void requestLocationPermissions() {
        locationPermLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private boolean isLocationProviderEnabled() {
        return workoutService != null && workoutService.isLocationProviderEnabled();
    }

    private void ensureActivityRecognitionAndStartSensors() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                        != PackageManager.PERMISSION_GRANTED) {
            activityRecPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION);
            return;
        }
        if (workoutService != null) {
            workoutService.startStepSensors();
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    // ---------------------------------------------------------------
    // Contrôle chronomètre & affichage en temps réel
    // ---------------------------------------------------------------

    private void toggle() {
        if (workoutService == null) {
            return;
        }
        if (!workoutService.isStarted()) {
            requestNotificationPermissionIfNeeded();
        }
        Intent serviceIntent = new Intent(this, WorkoutService.class);
        ContextCompat.startForegroundService(this, serviceIntent);
        workoutService.toggle();
    }

    private void reset() {
        if (workoutService != null) {
            workoutService.resetWorkout();
        }
    }

    /** Recalcule et affiche toutes les valeurs physiologiques en temps réel. */
    private void refresh() {
        int elapsed = workoutService != null ? workoutService.getElapsed() : 0;
        double distanceKm = workoutService != null ? workoutService.getDistanceKm() : 0.0;
        int steps = workoutService != null ? workoutService.getSteps() : 0;
        double currentSpeedKmh = workoutService != null ? workoutService.getCurrentSpeedKmh() : 0.0;
        double treadmillSpeedKmh = workoutService != null ? workoutService.getTreadmillSpeedKmh() : 7.5;
        double inclinePercent = workoutService != null ? workoutService.getInclinePercent() : 1.0;
        boolean running = workoutService != null && workoutService.isRunning();
        boolean started = workoutService != null && workoutService.isStarted();
        boolean demoSimulation = workoutService != null && workoutService.isDemoSimulation();
        boolean hasGpsFix = workoutService != null && workoutService.hasGpsFix();
        float lastAccuracyMeters = workoutService != null ? workoutService.getLastAccuracyMeters() : 0f;
        boolean hasStepSensor = workoutService != null && workoutService.hasStepSensor();
        int trackingMode = workoutService != null
                ? workoutService.getTrackingMode()
                : FitnessCalculator.MODE_GPS;
        List<double[]> routePoints = workoutService != null
                ? workoutService.getRoutePoints()
                : new ArrayList<>();

        double avgSpeed = (elapsed > 0) ? (distanceKm / (elapsed / 3600.0)) : 0.0;
        double displaySpeed = running ? Math.max(currentSpeedKmh, avgSpeed) : avgSpeed;
        double activeIncline = isTreadmill() ? inclinePercent : 0.0;

        int kcal = FitnessCalculator.calculateCalories(
                type, elapsed, distanceKm, activeIncline,
                DataStore.weightKg, DataStore.heightCm, DataStore.age, DataStore.isMale);

        tvTimer.setText(DataStore.formatDuration(elapsed));
        tvDistance.setText(getString(R.string.unit_km, distanceKm));
        tvCalories.setText(getString(R.string.unit_kcal, kcal));
        tvSpeed.setText(FitnessCalculator.formatSpeed(displaySpeed));
        tvPace.setText(FitnessCalculator.formatPace(displaySpeed));

        if (type == FitnessCalculator.TYPE_BIKE) {
            tvSteps.setText("—");
        } else {
            tvSteps.setText(String.valueOf(steps));
        }

        if (isTreadmill()) {
            tvInclineDisplay.setText(getString(R.string.treadmill_incline_value, inclinePercent));
            tvTreadmillSpeed.setText(getString(R.string.treadmill_speed_value, treadmillSpeedKmh));
            tvTreadmillIncline.setText(getString(R.string.treadmill_incline_value, inclinePercent));

            if (trackingMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
                tvTrackingStatus.setText(hasStepSensor
                        ? getString(R.string.treadmill_status_on_me, steps)
                        : getString(R.string.treadmill_status_on_me_no_sensor));
                if (tvTreadmillCurrentMode != null) {
                    tvTreadmillCurrentMode.setText("Mode : Téléphone sur vous " + (hasStepSensor ? "• Capteur actif" : "• Cadence estimée"));
                }
            } else {
                tvTrackingStatus.setText(R.string.treadmill_status_on_machine);
                if (tvTreadmillCurrentMode != null) {
                    tvTreadmillCurrentMode.setText(String.format(Locale.getDefault(), "Mode : Posé sur le tapis • Vitesse : %.1f km/h", treadmillSpeedKmh));
                }
            }
        } else {
            tvInclineDisplay.setText("");
            if (demoSimulation) {
                tvTrackingStatus.setText(R.string.gps_status_sim);
            } else if (!hasLocationPermission()) {
                tvTrackingStatus.setText(R.string.gps_status_denied);
            } else if (!isLocationProviderEnabled()) {
                tvTrackingStatus.setText(R.string.gps_status_disabled);
            } else if (hasGpsFix) {
                tvTrackingStatus.setText(getString(R.string.gps_status_active,
                        Math.round(lastAccuracyMeters), routePoints.size()));
            } else {
                tvTrackingStatus.setText(R.string.gps_status_searching);
            }

            tvRoutePoints.setText(getString(R.string.route_points_count, routePoints.size()));
            routeMapView.setRoutePoints(routePoints);
        }

        if (running) {
            btnToggle.setImageResource(R.drawable.ic_pause);
            btnToggle.setContentDescription(getString(R.string.btn_pause));
        } else if (started) {
            btnToggle.setImageResource(R.drawable.ic_play);
            btnToggle.setContentDescription(getString(R.string.btn_resume));
        } else {
            btnToggle.setImageResource(R.drawable.ic_play);
            btnToggle.setContentDescription(getString(R.string.btn_start));
        }
    }

    // ---------------------------------------------------------------
    // Fin de séance
    // ---------------------------------------------------------------

    private void confirmFinish() {
        int elapsed = workoutService != null ? workoutService.getElapsed() : 0;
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
        if (workoutService == null) {
            finish();
            return;
        }
        int elapsed = workoutService.getElapsed();
        int steps = workoutService.getSteps();
        double distanceKm = workoutService.getDistanceKm();
        double activeIncline = isTreadmill() ? workoutService.getInclinePercent() : 0.0;
        int finalMode = workoutService.isDemoSimulation()
                ? FitnessCalculator.MODE_SIMULATION
                : workoutService.getTrackingMode();
        List<double[]> routePoints = new ArrayList<>(workoutService.getRoutePoints());

        Workout workout = DataStore.createWorkout(
                type, elapsed, steps, distanceKm, activeIncline, finalMode, routePoints, DataStore.nowString());
        DataStore.addWorkout(workout);

        workoutService.finishAndStop();

        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DataStore.EXTRA_DURATION, workout.getDurationSec());
        intent.putExtra(DataStore.EXTRA_STEPS, workout.getSteps());
        intent.putExtra(DataStore.EXTRA_DISTANCE, workout.getDistanceKm());
        intent.putExtra(DataStore.EXTRA_CALORIES, workout.getCalories());
        intent.putExtra(DataStore.EXTRA_SPEED, workout.getAvgSpeedKmh());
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
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem simItem = menu.findItem(R.id.action_toggle_sim);
        if (simItem != null) {
            simItem.setVisible(!isTreadmill());
            simItem.setCheckable(true);
            simItem.setChecked(workoutService != null && workoutService.isDemoSimulation());
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_toggle_sim) {
            if (workoutService != null) {
                workoutService.setDemoSimulation(!workoutService.isDemoSimulation());
            }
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
