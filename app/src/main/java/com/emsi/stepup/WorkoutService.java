/*
 * Projet : Step Up
 * Fichier : WorkoutService.java
 * Description : Service au premier plan (Foreground Service) maintenant le suivi GPS, capteurs et
 *               chronomètre actifs même lorsque l'écran est éteint ou l'application en arrière-plan.
 * Responsable(s) :
 * - HAJIB Yassine
 */
package com.emsi.stepup;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class WorkoutService extends Service implements LocationListener, SensorEventListener {

    public interface StateListener {
        void onWorkoutStateChanged();
    }

    public class LocalBinder extends Binder {
        public WorkoutService getService() {
            return WorkoutService.this;
        }
    }

    private static final String CHANNEL_ID = "stepup_workout";
    private static final int NOTIF_ID = 1001;
    private static final long WAKE_LOCK_TIMEOUT_MS = 4L * 60L * 60L * 1000L;

    private final IBinder binder = new LocalBinder();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private StateListener stateListener;

    private NotificationManager notificationManager;
    private PowerManager.WakeLock wakeLock;
    private boolean isForeground = false;

    // État de la séance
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
    private long lastPreciseFixMs = 0L;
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

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (running) {
                elapsed++;
                onSecondTick();
                updateNotificationIfForeground();
                notifyListener();
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        DataStore.init(this);
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createNotificationChannel();

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            hasStepSensor = (stepDetectorSensor != null || accelSensor != null);
        }

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "StepUp::WorkoutWakeLock");
            wakeLock.setReferenceCounted(false);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
        stopLocationUpdates();
        stopStepSensors();
        releaseWakeLock();
    }

    public void setStateListener(@Nullable StateListener listener) {
        this.stateListener = listener;
    }

    private void notifyListener() {
        if (stateListener != null) {
            stateListener.onWorkoutStateChanged();
        }
    }

    // ---------------------------------------------------------------
    // Configuration & Contrôle de la séance
    // ---------------------------------------------------------------

    public void configureIfIdle(int sportType) {
        if (!started && elapsed == 0) {
            this.type = sportType;
            this.trackingMode = isTreadmill()
                    ? FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE
                    : FitnessCalculator.MODE_GPS;
        }
    }

    public void toggle() {
        if (running) {
            running = false;
            handler.removeCallbacks(ticker);
            releaseWakeLock();
            updateNotificationIfForeground();
        } else {
            running = true;
            started = true;
            ensureForeground();
            acquireWakeLock();
            if (!isTreadmill() && hasLocationPermission() && !demoSimulation) {
                startLocationUpdates();
            } else if (isTreadmill() && trackingMode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
                startStepSensors();
            }
            handler.removeCallbacks(ticker);
            handler.postDelayed(ticker, 1000);
            updateNotificationIfForeground();
        }
        notifyListener();
    }

    public void resetWorkout() {
        running = false;
        started = false;
        elapsed = 0;
        distanceKm = 0.0;
        steps = 0;
        currentSpeedKmh = 0.0;
        lastValidLocation = null;
        lastPreciseFixMs = 0L;
        routePoints.clear();
        handler.removeCallbacks(ticker);
        releaseWakeLock();
        stopForegroundTracking();
        notifyListener();
    }

    public void finishAndStop() {
        running = false;
        handler.removeCallbacks(ticker);
        stopLocationUpdates();
        stopStepSensors();
        releaseWakeLock();
        stopForegroundTracking();
        started = false;
        elapsed = 0;
        distanceKm = 0.0;
        steps = 0;
        currentSpeedKmh = 0.0;
        lastValidLocation = null;
        routePoints.clear();
        stopSelf();
    }

    public void setTrackingMode(int mode) {
        this.trackingMode = mode;
        if (isTreadmill()) {
            if (mode == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) {
                startStepSensors();
            } else {
                stopStepSensors();
            }
        }
        if (isForeground) {
            ensureForeground();
        }
        notifyListener();
    }

    public void setDemoSimulation(boolean sim) {
        this.demoSimulation = sim;
        if (sim) {
            stopLocationUpdates();
        } else if (hasLocationPermission() && !isTreadmill()) {
            startLocationUpdates();
        }
        notifyListener();
    }

    public void adjustTreadmillSpeed(double deltaKmh) {
        treadmillSpeedKmh = Math.max(1.0, Math.min(22.0, treadmillSpeedKmh + deltaKmh));
        notifyListener();
    }

    public void adjustIncline(double deltaPercent) {
        inclinePercent = Math.max(0.0, Math.min(15.0, inclinePercent + deltaPercent));
        notifyListener();
    }

    // ---------------------------------------------------------------
    // Foreground Notification & WakeLock
    // ---------------------------------------------------------------

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notif_channel_workout),
                    NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private int resolveForegroundServiceType() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (!isTreadmill() && hasLocationPermission()) {
                return ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            }
            if (hasActivityRecognitionPermission()) {
                return ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH;
            }
            return ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (!isTreadmill() && hasLocationPermission()) {
                return ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            }
        }
        return 0;
    }

    private void ensureForeground() {
        try {
            ServiceCompat.startForeground(
                    this,
                    NOTIF_ID,
                    buildNotification(),
                    resolveForegroundServiceType());
            isForeground = true;
        } catch (Exception ignored) {
            // Fallback si une restriction système bloque le type choisi
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceCompat.startForeground(
                            this,
                            NOTIF_ID,
                            buildNotification(),
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
                    isForeground = true;
                }
            } catch (Exception ignored2) {
            }
        }
    }

    private void stopForegroundTracking() {
        if (isForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            isForeground = false;
        }
    }

    private void updateNotificationIfForeground() {
        if (isForeground && notificationManager != null) {
            notificationManager.notify(NOTIF_ID, buildNotification());
        }
    }

    private Notification buildNotification() {
        String[] types = getResources().getStringArray(R.array.workout_types);
        String typeName = (type >= 0 && type < types.length) ? types[type] : types[0];
        String duration = DataStore.formatDuration(elapsed);
        int kcal = getCurrentCalories();

        String content = running
                ? getString(R.string.notif_workout_running, duration, distanceKm, kcal)
                : getString(R.string.notif_workout_paused, duration, distanceKm, kcal);

        Intent openIntent = new Intent(this, WorkoutActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        openIntent.putExtra(DataStore.EXTRA_TYPE, type);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_flame)
                .setContentTitle(getString(R.string.notif_workout_title, typeName))
                .setContentText(content)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void acquireWakeLock() {
        if (wakeLock != null && !wakeLock.isHeld()) {
            wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
        }
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }

    // ---------------------------------------------------------------
    // GPS & Capteurs
    // ---------------------------------------------------------------

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasActivityRecognitionPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return true;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isLocationProviderEnabled() {
        if (locationManager == null) {
            return false;
        }
        boolean gps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean net = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        boolean fused = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER);
        return gps || net || fused;
    }

    @SuppressLint("MissingPermission")
    public void startLocationUpdates() {
        if (locationManager == null || !hasLocationPermission() || demoSimulation || isTreadmill()) {
            return;
        }
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.FUSED_PROVIDER, 1000L, 0f, this);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 0f, this);
            }

            if (!hasGpsFix) {
                seedLastKnownLocation();
            }
        } catch (SecurityException ignored) {
        }
    }

    @SuppressLint("MissingPermission")
    private void seedLastKnownLocation() {
        Location best = null;
        String[] providers = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new String[]{LocationManager.GPS_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER}
                : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};

        long twoMinutesAgo = System.currentTimeMillis() - 120_000L;
        for (String provider : providers) {
            try {
                Location loc = locationManager.getLastKnownLocation(provider);
                if (loc != null && loc.getTime() >= twoMinutesAgo
                        && (!loc.hasAccuracy() || loc.getAccuracy() <= 100f)) {
                    if (best == null || loc.getTime() > best.getTime()) {
                        best = loc;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        if (best != null) {
            hasGpsFix = true;
            lastAccuracyMeters = best.hasAccuracy() ? best.getAccuracy() : 15f;
            lastValidLocation = best;
            if (routePoints.isEmpty()) {
                routePoints.add(new double[]{best.getLatitude(), best.getLongitude()});
            }
            notifyListener();
        }
    }

    public void stopLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    public void startStepSensors() {
        if (sensorManager == null || !hasActivityRecognitionPermission()) {
            return;
        }
        sensorManager.unregisterListener(this);
        if (stepDetectorSensor != null) {
            sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_NORMAL);
        } else if (accelSensor != null) {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    public void stopStepSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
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
                if (System.currentTimeMillis() - lastStepTimestampMs > 2500L) {
                    currentSpeedKmh = 0.0;
                }
            }
        } else if (demoSimulation) {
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
            if (elapsed > 0 && distanceKm > 0 && currentSpeedKmh == 0.0) {
                currentSpeedKmh = distanceKm / (elapsed / 3600.0);
            }
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (isTreadmill() || demoSimulation) {
            return;
        }
        float accuracy = location.hasAccuracy() ? location.getAccuracy() : 15f;
        if (accuracy > 100f) {
            return;
        }

        long now = System.currentTimeMillis();
        String provider = location.getProvider();
        boolean isPreciseProvider = LocationManager.GPS_PROVIDER.equals(provider)
                || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && LocationManager.FUSED_PROVIDER.equals(provider));

        if (!isPreciseProvider && (now - lastPreciseFixMs) < 10_000L) {
            // Un fournisseur GPS/Fused récent est actif : on ignore les sauts Network
            return;
        }
        if (isPreciseProvider) {
            lastPreciseFixMs = now;
        }

        hasGpsFix = true;
        lastAccuracyMeters = accuracy;

        if (!running) {
            lastValidLocation = location;
            if (routePoints.isEmpty()) {
                routePoints.add(new double[]{location.getLatitude(), location.getLongitude()});
            }
            notifyListener();
            return;
        }

        // Pour l'accumulation de distance, on filtre les points trop imprécis
        if (accuracy > 65f) {
            notifyListener();
            return;
        }

        if (lastValidLocation != null) {
            float deltaM = lastValidLocation.distanceTo(location);
            long deltaTimeMs = Math.max(500L, location.getTime() - lastValidLocation.getTime());
            double instantSpeedKmh = (deltaM / (deltaTimeMs / 1000.0)) * 3.6;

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
        notifyListener();
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        notifyListener();
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        notifyListener();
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
        notifyListener();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Non utilisé
    }

    // ---------------------------------------------------------------
    // Getters d'état
    // ---------------------------------------------------------------

    public boolean isTreadmill() {
        return type == FitnessCalculator.TYPE_TREADMILL;
    }

    public int getType() {
        return type;
    }

    public int getTrackingMode() {
        return trackingMode;
    }

    public int getElapsed() {
        return elapsed;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isStarted() {
        return started;
    }

    public boolean isDemoSimulation() {
        return demoSimulation;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public int getSteps() {
        return steps;
    }

    public double getCurrentSpeedKmh() {
        return currentSpeedKmh;
    }

    public double getTreadmillSpeedKmh() {
        return treadmillSpeedKmh;
    }

    public double getInclinePercent() {
        return inclinePercent;
    }

    public boolean hasGpsFix() {
        return hasGpsFix;
    }

    public float getLastAccuracyMeters() {
        return lastAccuracyMeters;
    }

    public boolean hasStepSensor() {
        return hasStepSensor;
    }

    public List<double[]> getRoutePoints() {
        return routePoints;
    }

    public int getCurrentCalories() {
        double activeIncline = isTreadmill() ? inclinePercent : 0.0;
        return FitnessCalculator.calculateCalories(
                type, elapsed, distanceKm, activeIncline,
                DataStore.weightKg, DataStore.heightCm, DataStore.age, DataStore.isMale);
    }
}
