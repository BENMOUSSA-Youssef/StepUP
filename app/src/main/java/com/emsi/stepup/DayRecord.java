/*
 * Projet : Step Up
 * Fichier : DayRecord.java
 * Description : Modèle de données d'une journée (pas, distance, calories)
 * Responsable(s) :
 * - BENMOUSSA Youssef
 * - HAJIB Yassine
 * - DARAANE Yahya
 */
package com.emsi.stepup;

public class DayRecord {

    private final String date;       // dd/MM/yyyy
    private final String dayName;    // lun., mar., ...
    private final String shortDate;  // dd/MM
    private final int steps;
    private final double distanceKm;
    private final int calories;

    public DayRecord(String date, String dayName, String shortDate,
                     int steps, double distanceKm, int calories) {
        this.date = date;
        this.dayName = dayName;
        this.shortDate = shortDate;
        this.steps = steps;
        this.distanceKm = distanceKm;
        this.calories = calories;
    }

    public String getDate() { return date; }
    public String getDayName() { return dayName; }
    public String getShortDate() { return shortDate; }
    public int getSteps() { return steps; }
    public double getDistanceKm() { return distanceKm; }
    public int getCalories() { return calories; }
}
