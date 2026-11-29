/*
 * Projet : Step Up
 * Fichier : WorkoutActivity.java
 * Description : Enregistrement d'une séance sportive (GPS réel en extérieur, mode double pour tapis roulant,
 *               calcul physiologique des calories selon le profil corporel)
 * Responsable(s) :
 * - HAJIB Yassine
 */
package com.emsi.stepup;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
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
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Locale;

public class WorkoutActivity extends AppCompatActivity implements LocationListener, SensorEventListener {

    private static final String KEY_ELAPSED = "elapsed";
    private static final String KEY_RUNNING = "running";
    private static final String KEY_STARTED = "started";
    private static final String KEY_DISTANCE = "distance";
    private static final String KEY_STEPS = "steps";
    private static final String KEY_SPEED = "speed";
    private static final String KEY_INCLINE = "incline";
    private static final String KEY_MODE = "mode";
    private static final String KEY_SIM = "sim";
    private static final String KEY_ROUTE = "route";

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

    private final Handler handler = new Handler(Looper.getMainLooper());

    private int type = FitnessCalculator.TYPE_WALK;
    private int trackingMode = FitnessCalculator.MODE_GPS;
    private int elapsed = 0;
    private boolean running = false;
    private boolean started = false;
    private boolean demoSimulation = false;

    private double distanceKm = 0.0;
    private int steps = 0;
    private double currentSpeedKmh = 0.0;
    private double treadmillSpeedKmh = 7.5;
    private double inclinePercent = 1.0;

    // GPS
    private LocationManager locationManager;
    private Location lastValidLocation = null;
    private float lastAccuracyMeters = 0f;
    private boolean hasGpsFix = false;
    private boolean gpsPermissionDenied = false;
    private final ArrayList<double[]> routePoints = new ArrayList<>();
    private double simAngleRad = 0.0;

    // Capteurs pour Tapis roulant (téléphone sur soi)
    private SensorManager sensorManager;
    private Sensor stepDetectorSensor;
    private Sensor accelSensor;
    private boolean hasStepSensor = false;
    private long lastStepTimestampMs = 0L;
    private float accelLastMag = SensorManager.GRAVITY_EARTH;
    private long lastAccelStepMs = 0L;

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarse = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    gpsPermissionDenied = false;
                    startLocationUpdates();
                } else {
                    gpsPermissionDenied = true;
                }
                refresh();
            });

    private final ActivityResultLauncher<String> activityRecPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (Boolean.TRUE.equals(granted)) {
                    startStepSensors();
                }
                refresh();
            });

    // Tâche exécutée chaque seconde
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (running) {
                elapsed++;
                onSecondTick();
                refresh();
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);
        setContentView(R.layout.activity_workout);

        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
        }

        TextView tvType = findViewById(R.id.tvWorkoutType);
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
        String[] types = getResources().getStringArray(R.array.workout_types);
        String typeName = (type >= 0 && type < types.length) ? types[type] : types[0];
        tvType.setText(getString(R.string.workout_type_label, typeName));

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            hasStepSensor = (stepDetectorSensor != null || accelSensor != null);
        }

        if (savedInstanceState != null) {
            elapsed = savedInstanceState.getInt(KEY_ELAPSED, 0);
            running = savedInstanceState.getBoolean(KEY_RUNNING, false);
            started = savedInstanceState.getBoolean(KEY_STARTED, false);
            distanceKm = savedInstanceState.getDouble(KEY_DISTANCE, 0.0);
            steps = savedInstanceState.getInt(KEY_STEPS, 0);
            treadmillSpeedKmh = savedInstanceState.getDouble(KEY_SPEED, 7.5);
            inclinePercent = savedInstanceState.getDouble(KEY_INCLINE, 1.0);
            trackingMode = savedInstanceState.getInt(KEY_MODE, defaultModeForType());
            demoSimulation = savedInstanceState.getBoolean(KEY_SIM, false);
            String savedRoute = savedInstanceState.getString(KEY_ROUTE, "");
            routePoints.clear();
            routePoints.addAll(Workout.deserializeRoute(savedRoute));
            if (running) {
                handler.postDelayed(ticker, 1000);
            }
        } else {
            trackingMode = defaultModeForType();
            if (isTreadmill()) {
                askTreadmillPhonePosition();
            } else {
                ensureLocationAccess(typeName);
            }
        }

        configureModeVisibility();
        setupTreadmillControls();

        tvTrackingStatus.setOnClickListener(v -> {
            if (!isTreadmill()) {
                if (!hasLocationPermission()) {
                    requestLocationPermissions();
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
    protected void onResume() {
        super.onResume();
        if (!isTreadmill() && hasLocationPermission() && !demoSimulation) {
            startLocationUpdates();
        }
        if (isTreadmill() && trackingMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
            startStepSensors();
        }
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // On conserve le suivi si la séance est active, mais on arrête les capteurs si la séance est en pause
        if (!running) {
            stopLocationUpdates();
            stopStepSensors();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ELAPSED, elapsed);
        outState.putBoolean(KEY_RUNNING, running);
        outState.putBoolean(KEY_STARTED, started);
        outState.putDouble(KEY_DISTANCE, distanceKm);
        outState.putInt(KEY_STEPS, steps);
        outState.putDouble(KEY_SPEED, treadmillSpeedKmh);
        outState.putDouble(KEY_INCLINE, inclinePercent);
        outState.putInt(KEY_MODE, trackingMode);
        outState.putBoolean(KEY_SIM, demoSimulation);
        outState.putString(KEY_ROUTE, Workout.serializeRoute(routePoints));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
        stopLocationUpdates();
        stopStepSensors();
    }

    // ---------------------------------------------------------------
    // Configuration sport / permissions
    // ---------------------------------------------------------------

    private boolean isTreadmill() {
        return type == FitnessCalculator.TYPE_TREADMILL;
    }

    private int defaultModeForType() {
        return isTreadmill()
                ? FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE
                : FitnessCalculator.MODE_GPS;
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
            treadmillSpeedKmh = Math.max(1.0, treadmillSpeedKmh - 0.5);
            refresh();
        });
        findViewById(R.id.btnSpeedPlus).setOnClickListener(v -> {
            treadmillSpeedKmh = Math.min(22.0, treadmillSpeedKmh + 0.5);
            refresh();
        });
        findViewById(R.id.btnInclineMinus).setOnClickListener(v -> {
            inclinePercent = Math.max(0.0, inclinePercent - 1.0);
            refresh();
        });
        findViewById(R.id.btnInclinePlus).setOnClickListener(v -> {
            inclinePercent = Math.min(15.0, inclinePercent + 1.0);
            refresh();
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

        if (trackingMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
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
                trackingMode = FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER;
                ensureActivityRecognitionAndStartSensors();
            } else {
                trackingMode = FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE;
                stopStepSensors();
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
            startLocationUpdates();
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
        if (locationManager == null) {
            return false;
        }
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        if (locationManager == null || !hasLocationPermission() || demoSimulation) {
            return;
        }
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1500L, 2f, this);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 5f, this);
            }
        } catch (SecurityException ignored) {
        }
    }

    private void stopLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    private void ensureActivityRecognitionAndStartSensors() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                        != PackageManager.PERMISSION_GRANTED) {
            activityRecPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION);
            return;
        }
        startStepSensors();
    }

    private void startStepSensors() {
        if (sensorManager == null) {
            return;
        }
        if (stepDetectorSensor != null) {
            sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_NORMAL);
        } else if (accelSensor != null) {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void stopStepSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    // ---------------------------------------------------------------
    // Contrôle chronomètre & calcul en temps réel
    // ---------------------------------------------------------------

    private void toggle() {
        if (running) {
            running = false;
            handler.removeCallbacks(ticker);
        } else {
            running = true;
            started = true;
            if (!isTreadmill() && hasLocationPermission() && !demoSimulation) {
                startLocationUpdates();
            } else if (isTreadmill() && trackingMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
                startStepSensors();
            }
            handler.postDelayed(ticker, 1000);
        }
        refresh();
    }

    private void reset() {
        running = false;
        started = false;
        elapsed = 0;
        distanceKm = 0.0;
        steps = 0;
        currentSpeedKmh = 0.0;
        lastValidLocation = null;
        routePoints.clear();
        handler.removeCallbacks(ticker);
        refresh();
    }

    private void onSecondTick() {
        if (isTreadmill()) {
            if (trackingMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE || !hasStepSensor) {
                currentSpeedKmh = treadmillSpeedKmh;
                distanceKm += treadmillSpeedKmh / 3600.0;
                steps = FitnessCalculator.estimateStepsFromDistance(
                        distanceKm, DataStore.heightCm, DataStore.isMale,
                        FitnessCalculator.TYPE_TREADMILL, treadmillSpeedKmh);
            } else {
                // Téléphone sur soi avec capteur : si aucun pas depuis > 2.5s, vitesse instantanée baisse à 0
                if (System.currentTimeMillis() - lastStepTimestampMs > 2500L) {
                    currentSpeedKmh = 0.0;
                }
            }
        } else if (demoSimulation) {
            // Mode démo : génère une boucle réaliste pour tester sans se déplacer
            double speed = DataStore.SPEED_KMH[type];
            currentSpeedKmh = speed;
            distanceKm += speed / 3600.0;
            steps = FitnessCalculator.estimateStepsFromDistance(
                    distanceKm, DataStore.heightCm, DataStore.isMale, type, speed);

            simAngleRad += 0.12;
            double radiusDeg = (type == FitnessCalculator.TYPE_BIKE) ? 0.004 : 0.0018;
            double lat = 33.5731 + radiusDeg * Math.sin(simAngleRad);
            double lon = -7.5898 + radiusDeg * Math.cos(simAngleRad);
            routePoints.add(new double[]{lat, lon});
        } else {
            // GPS actif : vitesse moyenne globale si aucun mouvement récent n'a fourni la vitesse instantanée
            if (elapsed > 0 && distanceKm > 0 && currentSpeedKmh == 0.0) {
                currentSpeedKmh = distanceKm / (elapsed / 3600.0);
            }
        }
    }

    /** Recalcule et affiche toutes les valeurs physiologiques en temps réel. */
    private void refresh() {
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
    // Callbacks GPS & Capteurs
    // ---------------------------------------------------------------

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (isTreadmill() || demoSimulation) {
            return;
        }
        // Filtrer les points trop imprécis
        if (location.hasAccuracy() && location.getAccuracy() > 40f) {
            return;
        }
        hasGpsFix = true;
        lastAccuracyMeters = location.hasAccuracy() ? location.getAccuracy() : 10f;

        if (!running) {
            lastValidLocation = location;
            if (routePoints.isEmpty()) {
                routePoints.add(new double[]{location.getLatitude(), location.getLongitude()});
            }
            refresh();
            return;
        }

        if (lastValidLocation != null) {
            float deltaM = lastValidLocation.distanceTo(location);
            long deltaTimeMs = Math.max(500L, location.getTime() - lastValidLocation.getTime());
            double instantSpeedKmh = (deltaM / (deltaTimeMs / 1000.0)) * 3.6;

            // Ignorer le bruit stationnaire (< 1.5 m) et les sauts aberrants (> 65 km/h)
            if (deltaM >= 1.5f && instantSpeedKmh <= 65.0) {
                distanceKm += deltaM / 1000.0;
                currentSpeedKmh = location.hasSpeed() && location.getSpeed() > 0.2f
                        ? location.getSpeed() * 3.6
                        : instantSpeedKmh;

                steps = FitnessCalculator.estimateStepsFromDistance(
                        distanceKm, DataStore.heightCm, DataStore.isMale, type, currentSpeedKmh);
                routePoints.add(new double[]{location.getLatitude(), location.getLongitude()});
                lastValidLocation = location;
            }
        } else {
            lastValidLocation = location;
            routePoints.add(new double[]{location.getLatitude(), location.getLongitude()});
        }
        refresh();
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        refresh();
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        refresh();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!running || !isTreadmill() || trackingMode != FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
            return;
        }
        if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            registerStepDetected();
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            float mag = (float) Math.sqrt(x * x + y * y + z * z);
            float delta = mag - accelLastMag;
            accelLastMag = mag;
            long now = System.currentTimeMillis();
            if (delta > 3.2f && now - lastAccelStepMs > 300L) {
                lastAccelStepMs = now;
                registerStepDetected();
            }
        }
    }

    private void registerStepDetected() {
        long now = System.currentTimeMillis();
        double estimatedSpeed = 7.5;
        if (lastStepTimestampMs > 0) {
            long dtMs = now - lastStepTimestampMs;
            if (dtMs > 200 && dtMs < 2500) {
                double stepsPerSec = 1000.0 / dtMs;
                double stride = FitnessCalculator.strideMeters(
                        DataStore.heightCm, DataStore.isMale, FitnessCalculator.TYPE_TREADMILL, 7.5);
                estimatedSpeed = Math.min(20.0, stepsPerSec * stride * 3.6);
            }
        }
        lastStepTimestampMs = now;
        steps++;
        double strideM = FitnessCalculator.strideMeters(
                DataStore.heightCm, DataStore.isMale, FitnessCalculator.TYPE_TREADMILL, estimatedSpeed);
        distanceKm += strideM / 1000.0;
        currentSpeedKmh = estimatedSpeed;
        refresh();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Non utilisé
    }

    // ---------------------------------------------------------------
    // Fin de séance
    // ---------------------------------------------------------------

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
        stopLocationUpdates();
        stopStepSensors();

        int finalMode = demoSimulation ? FitnessCalculator.MODE_SIMULATION : trackingMode;
        double activeIncline = isTreadmill() ? inclinePercent : 0.0;
        Workout workout = DataStore.createWorkout(
                type, elapsed, steps, distanceKm, activeIncline, finalMode, routePoints, DataStore.nowString());
        DataStore.addWorkout(workout);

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
            simItem.setChecked(demoSimulation);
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
            demoSimulation = !demoSimulation;
            if (demoSimulation) {
                stopLocationUpdates();
            } else if (hasLocationPermission()) {
                startLocationUpdates();
            }
            refresh();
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
