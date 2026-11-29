/*
 * Projet : Step Up
 * Fichier : Workout.java
 * Description : Modèle de données d'une séance (sport, durée, pas, distance, calories, vitesse, inclinaison, tracé GPS)
 * Responsable(s) :
 * - BENMOUSSA Youssef
 * - HAJIB Yassine
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Workout {

    private long id;
    private final int type;          // 0 = Marche, 1 = Course à pied, 2 = Vélo, 3 = Tapis roulant
    private final String date;       // format dd/MM/yyyy HH:mm
    private final int durationSec;
    private final int steps;
    private final double distanceKm;
    private final int calories;
    private final double avgSpeedKmh;
    private final double inclinePercent;
    private final int trackingMode;
    private final String routeSerialized;

    public Workout(int type, String date, int durationSec, int steps,
                   double distanceKm, int calories) {
        this(-1, type, date, durationSec, steps, distanceKm, calories,
                durationSec > 0 ? (distanceKm / (durationSec / 3600.0)) : 0.0,
                0.0, FitnessCalculator.MODE_SIMULATION, "");
    }

    public Workout(long id, int type, String date, int durationSec, int steps,
                   double distanceKm, int calories, double avgSpeedKmh,
                   double inclinePercent, int trackingMode, String routeSerialized) {
        this.id = id;
        this.type = type;
        this.date = date;
        this.durationSec = durationSec;
        this.steps = steps;
        this.distanceKm = distanceKm;
        this.calories = calories;
        this.avgSpeedKmh = avgSpeedKmh;
        this.inclinePercent = inclinePercent;
        this.trackingMode = trackingMode;
        this.routeSerialized = routeSerialized != null ? routeSerialized : "";
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public int getType() { return type; }
    public String getDate() { return date; }
    public int getDurationSec() { return durationSec; }
    public int getDurationSeconds() { return durationSec; }
    public int getSteps() { return steps; }
    public double getDistanceKm() { return distanceKm; }
    public int getCalories() { return calories; }
    public double getAvgSpeedKmh() { return avgSpeedKmh; }
    public double getInclinePercent() { return inclinePercent; }
    public int getTrackingMode() { return trackingMode; }
    public String getRouteSerialized() { return routeSerialized; }

    public List<double[]> getRoutePoints() {
        return deserializeRoute(routeSerialized);
    }

    public static String serializeRoute(List<double[]> points) {
        if (points == null || points.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < points.size(); i++) {
            double[] p = points.get(i);
            if (p != null && p.length >= 2) {
                if (sb.length() > 0) {
                    sb.append(';');
                }
                sb.append(String.format(Locale.US, "%.6f,%.6f", p[0], p[1]));
            }
        }
        return sb.toString();
    }

    public static List<double[]> deserializeRoute(String data) {
        List<double[]> list = new ArrayList<>();
        if (data == null || data.trim().isEmpty()) {
            return list;
        }
        String[] pairs = data.split(";");
        for (String pair : pairs) {
            String[] coords = pair.split(",");
            if (coords.length == 2) {
                try {
                    list.add(new double[]{
                            Double.parseDouble(coords[0]),
                            Double.parseDouble(coords[1])
                    });
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return list;
    }
}
