/*
 * Projet : Step Up
 * Fichier : DataStore.java
 * Description : Gestion des données utilisateur, séances, historique et persistance SQLite.
 * Responsable(s) :
 * - BENMOUSSA Youssef
 * - HAJIB Yassine
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class
 DataStore {

    // Clés utilisées pour transmettre des données entre activités (Intent.putExtra)
    public static final String EXTRA_USER = "extra_user";
    public static final String EXTRA_AGE = "extra_age";
    public static final String EXTRA_HEIGHT = "extra_height";
    public static final String EXTRA_WEIGHT = "extra_weight";
    public static final String EXTRA_IS_MALE = "extra_is_male";
    public static final String EXTRA_ACTIVITY_LEVEL = "extra_activity_level";
    public static final String EXTRA_TYPE = "extra_type";
    public static final String EXTRA_DURATION = "extra_duration";
    public static final String EXTRA_STEPS = "extra_steps";
    public static final String EXTRA_DISTANCE = "extra_distance";
    public static final String EXTRA_CALORIES = "extra_calories";
    public static final String EXTRA_SPEED = "extra_speed";
    public static final String EXTRA_PERIOD = "extra_period";
    public static final String EXTRA_DATE = "extra_date";
    public static final String EXTRA_GOAL = "extra_goal";

    // Paramètres de simulation / référence : Marche, Course à pied, Vélo, Tapis roulant
    public static final double[] SPEED_KMH = {5.0, 10.0, 18.0, 8.0};
    public static final double[] STEPS_PER_SEC = {1.8, 2.8, 0.0, 2.4};

    private static final String PREFS_NAME = "stepup_prefs";
    private static final String KEY_LAST_USER = "last_user";

    // Fallback mémoire pour les tests unitaires sans Context Android
    private static final ArrayList<DatabaseHelper.UserProfile> memoryUsers = new ArrayList<>();

    private static DatabaseHelper dbHelper = null;
    private static SharedPreferences prefs = null;

    public static String currentUser = "demo@stepup.ma";
    public static String currentName = "Demo";
    private static String currentPassword = "1234";
    public static int age = 22;
    public static int heightCm = 175;
    public static int weightKg = 70;
    public static boolean isMale = true;
    public static int activityLevel = 1;
    public static int goal = 8000;
    public static int todaySteps = 6423;
    public static boolean reminderEnabled = false;
    public static String reminderTime = "08:00";

    public static final ArrayList<Workout> workouts = new ArrayList<>();
    public static final ArrayList<DayRecord> days = new ArrayList<>();

    static {
        seedMemoryDefaults();
    }

    private DataStore() { }

    public static synchronized void init(Context context) {
        if (context == null || dbHelper != null) {
            return;
        }
        Context appCtx = context.getApplicationContext();
        dbHelper = new DatabaseHelper(appCtx);
        prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Garantir la présence du compte démo en base
        if (dbHelper.getUser("demo@stepup.ma") == null) {
            DatabaseHelper.UserProfile demo = createDefaultProfile("Demo", "demo@stepup.ma", "1234");
            dbHelper.upsertUser(demo);
            seedDemoHistoryInDb("demo@stepup.ma");
        }

        String savedEmail = prefs.getString(KEY_LAST_USER, "demo@stepup.ma");
        if (dbHelper.getUser(savedEmail) != null) {
            loadUserFromDb(savedEmail);
        } else {
            loadUserFromDb("demo@stepup.ma");
        }
    }

    private static void seedMemoryDefaults() {
        memoryUsers.clear();
        memoryUsers.add(createDefaultProfile("Demo", "demo@stepup.ma", "1234"));
        buildDays(todaySteps);
        workouts.clear();
        buildDemoWorkoutsIntoList(workouts);
    }

    private static DatabaseHelper.UserProfile createDefaultProfile(String name, String email, String password) {
        DatabaseHelper.UserProfile u = new DatabaseHelper.UserProfile();
        u.name = name;
        u.email = email;
        u.password = password;
        u.age = 22;
        u.heightCm = 175;
        u.weightKg = 70;
        u.isMale = true;
        u.activityLevel = 1;
        u.goal = 8000;
        u.reminderEnabled = false;
        u.reminderTime = "08:00";
        return u;
    }

    // ---------- Comptes ----------

    public static boolean login(String email, String password) {
        if (dbHelper != null) {
            DatabaseHelper.UserProfile u = dbHelper.getUser(email);
            if (u != null && u.password.equals(password)) {
                loadUserFromDb(u.email);
                saveLastUser(u.email);
                return true;
            }
            return false;
        }
        for (DatabaseHelper.UserProfile u : memoryUsers) {
            if (u.email.equalsIgnoreCase(email) && u.password.equals(password)) {
                applyProfile(u);
                return true;
            }
        }
        return false;
    }

    public static boolean register(String name, String email, String password, boolean male) {
        if (dbHelper != null) {
            if (dbHelper.getUser(email) != null) {
                return false;
            }
            DatabaseHelper.UserProfile u = createDefaultProfile(name, email, password);
            u.isMale = male;
            dbHelper.upsertUser(u);
            applyProfile(u);
            todaySteps = 0;
            workouts.clear();
            buildDays(0);
            for (DayRecord d : days) {
                dbHelper.upsertDayRecord(email, d);
            }
            saveLastUser(email);
            return true;
        }
        for (DatabaseHelper.UserProfile u : memoryUsers) {
            if (u.email.equalsIgnoreCase(email)) {
                return false;
            }
        }
        DatabaseHelper.UserProfile u = createDefaultProfile(name, email, password);
        u.isMale = male;
        memoryUsers.add(u);
        applyProfile(u);
        todaySteps = 0;
        workouts.clear();
        buildDays(0);
        return true;
    }

    public static boolean register(String name, String email, String password) {
        return register(name, email, password, true);
    }

    public static void saveCurrentUserProfile(int newAge, int newHeightCm, int newWeightKg,
                                              boolean newIsMale, int newActivityLevel) {
        age = newAge;
        heightCm = newHeightCm;
        weightKg = newWeightKg;
        isMale = newIsMale;
        activityLevel = newActivityLevel;
        persistCurrentUser();
    }

    public static void saveGoals(int newGoal, boolean newReminderEnabled, String newReminderTime) {
        goal = newGoal;
        reminderEnabled = newReminderEnabled;
        reminderTime = newReminderTime;
        persistCurrentUser();
    }

    private static void persistCurrentUser() {
        if (dbHelper == null) {
            return;
        }
        DatabaseHelper.UserProfile u = dbHelper.getUser(currentUser);
        if (u == null) {
            u = createDefaultProfile(currentName, currentUser, currentPassword);
        }
        u.age = age;
        u.heightCm = heightCm;
        u.weightKg = weightKg;
        u.isMale = isMale;
        u.activityLevel = activityLevel;
        u.goal = goal;
        u.reminderEnabled = reminderEnabled;
        u.reminderTime = reminderTime;
        dbHelper.upsertUser(u);
    }

    private static void saveLastUser(String email) {
        if (prefs != null) {
            prefs.edit().putString(KEY_LAST_USER, email).apply();
        }
    }

    private static void loadUserFromDb(String email) {
        DatabaseHelper.UserProfile u = dbHelper.getUser(email);
        if (u == null) {
            return;
        }
        applyProfile(u);

        workouts.clear();
        workouts.addAll(dbHelper.getWorkouts(email));

        days.clear();
        SimpleDateFormat full = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE);
        SimpleDateFormat name = new SimpleDateFormat("EEE", Locale.FRANCE);
        SimpleDateFormat shortFmt = new SimpleDateFormat("dd/MM", Locale.FRANCE);
        for (int i = 29; i >= 0; i--) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, -i);
            String dateStr = full.format(c.getTime());
            DayRecord existing = dbHelper.getDayRecord(email, dateStr);
            if (existing != null) {
                days.add(existing);
            } else {
                DayRecord emptyDay = new DayRecord(dateStr, name.format(c.getTime()),
                        shortFmt.format(c.getTime()), 0, 0.0, 0);
                days.add(emptyDay);
                dbHelper.upsertDayRecord(email, emptyDay);
            }
        }
        todaySteps = days.isEmpty() ? 0 : days.get(days.size() - 1).getSteps();
    }

    private static void applyProfile(DatabaseHelper.UserProfile u) {
        currentUser = u.email;
        currentName = u.name;
        currentPassword = u.password;
        age = u.age;
        heightCm = u.heightCm;
        weightKg = u.weightKg;
        isMale = u.isMale;
        activityLevel = u.activityLevel;
        goal = u.goal;
        reminderEnabled = u.reminderEnabled;
        reminderTime = u.reminderTime;
    }

    // ---------- Calculs ----------

    /** Longueur d'un pas en mètres (marche), estimée à partir de la taille et du sexe. */
    public static double strideMeters() {
        return FitnessCalculator.strideMeters(heightCm, isMale, FitnessCalculator.TYPE_WALK, 5.0);
    }

    public static double distanceKmFromSteps(int steps) {
        return FitnessCalculator.distanceKmFromSteps(steps, heightCm, isMale, FitnessCalculator.TYPE_WALK, 5.0);
    }

    public static int caloriesFromSteps(int steps) {
        return FitnessCalculator.calculateDailyStepCalories(steps, weightKg, heightCm, age, isMale);
    }

    public static Workout createWorkout(int type, int durationSec, int steps, String date) {
        double km = SPEED_KMH[type] * durationSec / 3600.0;
        return createWorkout(type, durationSec, steps, km, 0.0,
                FitnessCalculator.MODE_SIMULATION, null, date);
    }

    public static Workout createWorkout(int type, int durationSec, int steps, double distanceKm,
                                        double inclinePercent, int trackingMode,
                                        List<double[]> routePoints, String date) {
        int kcal = FitnessCalculator.calculateCalories(
                type, durationSec, distanceKm, inclinePercent,
                weightKg, heightCm, age, isMale);
        double avgSpeed = durationSec > 0 ? (distanceKm / (durationSec / 3600.0)) : 0.0;
        String serialized = Workout.serializeRoute(routePoints);
        return new Workout(-1, type, date, durationSec, steps, distanceKm, kcal,
                avgSpeed, inclinePercent, trackingMode, serialized);
    }

    /** Ajoute une séance (en tête de liste), la persiste en SQLite et met à jour la journée. */
    public static void addWorkout(Workout w) {
        if (dbHelper != null) {
            dbHelper.insertWorkout(currentUser, w);
        }
        workouts.add(0, w);
        todaySteps += w.getSteps();

        if (!days.isEmpty()) {
            int last = days.size() - 1;
            DayRecord old = days.get(last);
            double newDistance = old.getDistanceKm() + w.getDistanceKm();
            int newCalories = old.getCalories() + w.getCalories();
            DayRecord updated = new DayRecord(old.getDate(), old.getDayName(), old.getShortDate(),
                    todaySteps, newDistance, newCalories);
            days.set(last, updated);
            if (dbHelper != null) {
                dbHelper.upsertDayRecord(currentUser, updated);
            }
        }
    }

    public static void deleteWorkout(Workout w) {
        if (w == null) {
            return;
        }
        workouts.remove(w);
        if (dbHelper != null) {
            dbHelper.deleteWorkout(w.getId());
        }
    }

    public static DayRecord getTodayRecord() {
        if (days.isEmpty()) {
            return new DayRecord(todayString(), "", "", todaySteps,
                    distanceKmFromSteps(todaySteps), caloriesFromSteps(todaySteps));
        }
        return days.get(days.size() - 1);
    }

    // ---------- Formats ----------

    public static String formatDuration(int sec) {
        return String.format(Locale.FRANCE, "%02d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
    }

    public static String todayString() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date());
    }

    public static String nowString() {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(new Date());
    }

    // ---------- Génération des données de démonstration ----------

    private static void buildDays(int initialTodaySteps) {
        days.clear();
        Random random = new Random(7);
        SimpleDateFormat full = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE);
        SimpleDateFormat name = new SimpleDateFormat("EEE", Locale.FRANCE);
        SimpleDateFormat shortFmt = new SimpleDateFormat("dd/MM", Locale.FRANCE);
        for (int i = 29; i >= 0; i--) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, -i);
            int steps = (i == 0) ? initialTodaySteps : (initialTodaySteps == 0 ? 0 : 3500 + random.nextInt(9000));
            days.add(new DayRecord(full.format(c.getTime()), name.format(c.getTime()),
                    shortFmt.format(c.getTime()), steps,
                    distanceKmFromSteps(steps), caloriesFromSteps(steps)));
        }
    }

    private static void buildDemoWorkoutsIntoList(List<Workout> target) {
        // {jours en arrière, type, durée en minutes, heure}
        int[][] demo = {
                {1, FitnessCalculator.TYPE_RUN, 35, 18},
                {2, FitnessCalculator.TYPE_TREADMILL, 30, 19},
                {3, FitnessCalculator.TYPE_WALK, 50, 7},
                {4, FitnessCalculator.TYPE_BIKE, 60, 17},
                {6, FitnessCalculator.TYPE_RUN, 28, 19},
                {9, FitnessCalculator.TYPE_WALK, 45, 8},
                {12, FitnessCalculator.TYPE_BIKE, 75, 16}
        };
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE);
        for (int[] d : demo) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, -d[0]);
            c.set(Calendar.HOUR_OF_DAY, d[3]);
            c.set(Calendar.MINUTE, 0);
            int sec = d[2] * 60;
            int type = d[1];
            int steps = (int) (sec * STEPS_PER_SEC[type]);
            double km = SPEED_KMH[type] * sec / 3600.0;
            double incline = (type == FitnessCalculator.TYPE_TREADMILL) ? 2.0 : 0.0;
            int mode = (type == FitnessCalculator.TYPE_TREADMILL)
                    ? FitnessCalculator.MODE_TREADMILL_PHONE_ON_MACHINE
                    : FitnessCalculator.MODE_GPS;

            List<double[]> sampleRoute = null;
            if (type == FitnessCalculator.TYPE_RUN && d[0] == 1) {
                sampleRoute = new ArrayList<>();
                sampleRoute.add(new double[]{33.5731, -7.5898});
                sampleRoute.add(new double[]{33.5745, -7.5882});
                sampleRoute.add(new double[]{33.5762, -7.5869});
                sampleRoute.add(new double[]{33.5770, -7.5890});
                sampleRoute.add(new double[]{33.5754, -7.5912});
                sampleRoute.add(new double[]{33.5733, -7.5901});
            }

            target.add(createWorkout(type, sec, steps, km, incline, mode, sampleRoute, fmt.format(c.getTime())));
        }
    }

    private static void seedDemoHistoryInDb(String email) {
        buildDays(6423);
        for (DayRecord d : days) {
            dbHelper.upsertDayRecord(email, d);
        }
        List<Workout> demoList = new ArrayList<>();
        buildDemoWorkoutsIntoList(demoList);
        // Insérer du plus ancien au plus récent pour garder l'ordre id DESC
        for (int i = demoList.size() - 1; i >= 0; i--) {
            dbHelper.insertWorkout(email, demoList.get(i));
        }
    }
}
