/*
 * Projet : Step Up
 * Fichier : DataStore.java
 * Description : Données fictives en mémoire (utilisateurs, séances, historique) et calculs.
 *               Sera remplacé par une base de données dans le prochain TP.
 * Responsable(s) :
 * - BENMOUSSA Youssef
 * - HAJIB Yassine
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class DataStore {

    // Clés utilisées pour transmettre des données entre activités (Intent.putExtra)
    public static final String EXTRA_USER = "extra_user";
    public static final String EXTRA_AGE = "extra_age";
    public static final String EXTRA_HEIGHT = "extra_height";
    public static final String EXTRA_WEIGHT = "extra_weight";
    public static final String EXTRA_TYPE = "extra_type";
    public static final String EXTRA_DURATION = "extra_duration";
    public static final String EXTRA_STEPS = "extra_steps";
    public static final String EXTRA_DISTANCE = "extra_distance";
    public static final String EXTRA_CALORIES = "extra_calories";
    public static final String EXTRA_PERIOD = "extra_period";
    public static final String EXTRA_DATE = "extra_date";
    public static final String EXTRA_GOAL = "extra_goal";

    // Paramètres de simulation par type : Marche, Course, Vélo
    public static final double[] SPEED_KMH = {5.0, 10.0, 18.0};
    public static final double[] KCAL_PER_KG_KM = {0.75, 1.0, 0.4};
    public static final double[] STEPS_PER_SEC = {1.8, 2.8, 0.0};

    // Utilisateurs : {nom, email, mot de passe}
    private static final ArrayList<String[]> users = new ArrayList<>();

    public static String currentUser = "";
    public static String currentName = "";
    public static int age = 22;
    public static int heightCm = 175;
    public static int weightKg = 70;
    public static int goal = 8000;
    public static int todaySteps = 6423;
    public static boolean reminderEnabled = false;
    public static String reminderTime = "08:00";

    public static final ArrayList<Workout> workouts = new ArrayList<>();
    public static final ArrayList<DayRecord> days = new ArrayList<>();

    static {
        users.add(new String[]{"Demo", "demo@stepup.ma", "1234"});
        currentUser = "demo@stepup.ma";
        currentName = "Demo";
        buildDays();
        buildWorkouts();
    }

    private DataStore() { }

    // ---------- Comptes ----------

    public static boolean login(String email, String password) {
        for (String[] u : users) {
            if (u[1].equalsIgnoreCase(email) && u[2].equals(password)) {
                currentUser = u[1];
                currentName = u[0];
                return true;
            }
        }
        return false;
    }

    public static boolean register(String name, String email, String password) {
        for (String[] u : users) {
            if (u[1].equalsIgnoreCase(email)) {
                return false;
            }
        }
        users.add(new String[]{name, email, password});
        currentUser = email;
        currentName = name;
        return true;
    }

    // ---------- Calculs ----------

    /** Longueur d'un pas en mètres, estimée à partir de la taille. */
    public static double strideMeters() {
        return heightCm * 0.415 / 100.0;
    }

    public static double distanceKmFromSteps(int steps) {
        return steps * strideMeters() / 1000.0;
    }

    public static int caloriesFromSteps(int steps) {
        return (int) Math.round(weightKg * distanceKmFromSteps(steps) * 0.75);
    }

    public static Workout createWorkout(int type, int durationSec, int steps, String date) {
        double km = SPEED_KMH[type] * durationSec / 3600.0;
        int kcal = (int) Math.round(weightKg * km * KCAL_PER_KG_KM[type]);
        return new Workout(type, date, durationSec, steps, km, kcal);
    }

    /** Ajoute une séance (en tête de liste) et met à jour les pas du jour. */
    public static void addWorkout(Workout w) {
        workouts.add(0, w);
        todaySteps += w.getSteps();
        int last = days.size() - 1;
        DayRecord old = days.get(last);
        days.set(last, new DayRecord(old.getDate(), old.getDayName(), old.getShortDate(),
                todaySteps, distanceKmFromSteps(todaySteps), caloriesFromSteps(todaySteps)));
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

    // ---------- Génération des données fictives ----------

    private static void buildDays() {
        Random random = new Random(7);
        SimpleDateFormat full = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE);
        SimpleDateFormat name = new SimpleDateFormat("EEE", Locale.FRANCE);
        SimpleDateFormat shortFmt = new SimpleDateFormat("dd/MM", Locale.FRANCE);
        for (int i = 29; i >= 0; i--) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, -i);
            int steps = (i == 0) ? todaySteps : 3500 + random.nextInt(9000);
            days.add(new DayRecord(full.format(c.getTime()), name.format(c.getTime()),
                    shortFmt.format(c.getTime()), steps,
                    distanceKmFromSteps(steps), caloriesFromSteps(steps)));
        }
    }

    private static void buildWorkouts() {
        // {jours en arrière, type, durée en minutes, heure}
        int[][] demo = {
                {1, 1, 35, 18}, {2, 0, 50, 7}, {4, 2, 60, 17},
                {6, 1, 28, 19}, {9, 0, 45, 8}, {12, 2, 75, 16}
        };
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE);
        for (int[] d : demo) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, -d[0]);
            c.set(Calendar.HOUR_OF_DAY, d[3]);
            c.set(Calendar.MINUTE, 0);
            int sec = d[2] * 60;
            int steps = (int) (sec * STEPS_PER_SEC[d[1]]);
            workouts.add(createWorkout(d[1], sec, steps, fmt.format(c.getTime())));
        }
    }
}
