/*
 * Projet : Step Up
 * Fichier : Workout.java
 * Description : Modèle de données d'une séance (type, date, durée, pas, distance, calories)
 * Responsable(s) :
 * - BENMOUSSA Youssef
 * - HAJIB Yassine
 * - DARAANE Yahya
 */
package com.emsi.stepup;

public class Workout {

    private final int type;          // 0 = Marche, 1 = Course, 2 = Vélo
    private final String date;       // format dd/MM/yyyy HH:mm
    private final int durationSec;
    private final int steps;
    private final double distanceKm;
    private final int calories;

    public Workout(int type, String date, int durationSec, int steps,
                   double distanceKm, int calories) {
        this.type = type;
        this.date = date;
        this.durationSec = durationSec;
        this.steps = steps;
        this.distanceKm = distanceKm;
        this.calories = calories;
    }

    public int getType() { return type; }
    public String getDate() { return date; }
    public int getDurationSec() { return durationSec; }
    public int getSteps() { return steps; }
    public double getDistanceKm() { return distanceKm; }
    public int getCalories() { return calories; }
}
