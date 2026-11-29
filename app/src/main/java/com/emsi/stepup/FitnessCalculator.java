/*
 * Projet : Step Up
 * Fichier : FitnessCalculator.java
 * Description : Calculs physiologiques (pas, distance, allure, vitesse, calories selon le profil corporel et le sport)
 */
package com.emsi.stepup;

import java.util.Locale;

public final class FitnessCalculator {

    public static final int TYPE_WALK = 0;
    public static final int TYPE_RUN = 1;
    public static final int TYPE_BIKE = 2;
    public static final int TYPE_TREADMILL = 3;

    public static final int MODE_GPS = 0;
    public static final int MODE_TREADMILL_PHONE_ON_USER = 1;
    public static final int MODE_TREADMILL_PHONE_ON_MACHINE = 2;
    public static final int MODE_SIMULATION = 3;

    private FitnessCalculator() { }

    /**
     * Longueur de foulée en mètres selon la taille, le sexe et l'activité.
     */
    public static double strideMeters(int heightCm, boolean isMale, int type, double speedKmh) {
        int clampedHeight = Math.max(100, Math.min(250, heightCm));
        if (type == TYPE_BIKE) {
            return 0.0;
        }
        double baseFactor = isMale ? 0.415 : 0.413;
        if (type == TYPE_RUN || (type == TYPE_TREADMILL && speedKmh >= 7.0)) {
            // La foulée s'allonge en course à pied et augmente légèrement avec la vitesse
            double runFactor = isMale ? 0.65 : 0.62;
            if (speedKmh > 10.0) {
                runFactor += Math.min(0.15, (speedKmh - 10.0) * 0.018);
            }
            return clampedHeight * runFactor / 100.0;
        }
        return clampedHeight * baseFactor / 100.0;
    }

    public static double distanceKmFromSteps(int steps, int heightCm, boolean isMale, int type, double speedKmh) {
        if (steps <= 0 || type == TYPE_BIKE) {
            return 0.0;
        }
        return steps * strideMeters(heightCm, isMale, type, speedKmh) / 1000.0;
    }

    /**
     * Estime le nombre de pas à partir d'une distance parcourue (0 pour le vélo).
     */
    public static int estimateStepsFromDistance(double distanceKm, int heightCm, boolean isMale, int type, double speedKmh) {
        if (distanceKm <= 0 || type == TYPE_BIKE) {
            return 0;
        }
        double stride = strideMeters(heightCm, isMale, type, speedKmh);
        if (stride <= 0) {
            return 0;
        }
        return (int) Math.round((distanceKm * 1000.0) / stride);
    }

    /**
     * Métabolisme de base (Mifflin-St Jeor) en kcal / 24h.
     */
    public static double calculateBmr(int weightKg, int heightCm, int age, boolean isMale) {
        int w = Math.max(30, Math.min(250, weightKg));
        int h = Math.max(100, Math.min(250, heightCm));
        int a = Math.max(10, Math.min(100, age));
        return (10.0 * w) + (6.25 * h) - (5.0 * a) + (isMale ? 5.0 : -161.0);
    }

    /**
     * Facteur correctif individuel basé sur le BMR par rapport au standard 1 kcal/kg/h.
     */
    public static double individualBmrFactor(int weightKg, int heightCm, int age, boolean isMale) {
        int w = Math.max(30, Math.min(250, weightKg));
        double bmrPerKgHour = calculateBmr(w, heightCm, age, isMale) / (24.0 * w);
        return Math.max(0.80, Math.min(1.25, bmrPerKgHour));
    }

    /**
     * Équivalent métabolique (MET) selon le sport, la vitesse (km/h) et l'inclinaison (%).
     * Basé sur les équations ACSM et le Compendium of Physical Activities.
     */
    public static double calculateMet(int type, double speedKmh, double inclinePercent) {
        double speed = Math.max(0.0, speedKmh);
        double grade = Math.max(0.0, Math.min(20.0, inclinePercent)) / 100.0;
        if (speed < 0.3) {
            return 0.0;
        }

        double speedMetersPerMin = speed * 1000.0 / 60.0;

        switch (type) {
            case TYPE_WALK: {
                // Équation ACSM marche : VO2 = 0.1 * v + 1.8 * v * grade + 3.5
                double vo2 = 0.1 * speedMetersPerMin + 1.8 * speedMetersPerMin * grade + 3.5;
                return Math.max(2.3, Math.min(8.5, vo2 / 3.5));
            }
            case TYPE_RUN: {
                // Équation ACSM course si >= 6.5 km/h, sinon transition marche rapide
                if (speed < 6.5) {
                    double vo2 = 0.1 * speedMetersPerMin + 1.8 * speedMetersPerMin * grade + 3.5;
                    return Math.max(3.5, vo2 / 3.5);
                }
                double vo2 = 0.2 * speedMetersPerMin + 0.9 * speedMetersPerMin * grade + 3.5;
                return Math.max(6.0, Math.min(18.0, vo2 / 3.5));
            }
            case TYPE_BIKE: {
                if (speed < 10.0) {
                    return 3.5 + speed * 0.15;
                } else if (speed < 16.0) {
                    return 4.0 + (speed - 10.0) * 0.33;
                } else if (speed < 19.0) {
                    return 6.0 + (speed - 16.0) * 0.45;
                } else if (speed < 22.5) {
                    return 7.5 + (speed - 19.0) * 0.45;
                } else if (speed < 26.0) {
                    return 9.2 + (speed - 22.5) * 0.50;
                } else {
                    return Math.min(16.0, 11.0 + (speed - 26.0) * 0.45);
                }
            }
            case TYPE_TREADMILL: {
                if (speed < 6.5) {
                    double vo2 = 0.1 * speedMetersPerMin + 1.8 * speedMetersPerMin * grade + 3.5;
                    return Math.max(2.3, Math.min(12.0, vo2 / 3.5));
                } else {
                    double vo2 = 0.2 * speedMetersPerMin + 0.9 * speedMetersPerMin * grade + 3.5;
                    return Math.max(6.0, Math.min(18.0, vo2 / 3.5));
                }
            }
            default:
                return 3.5;
        }
    }

    /**
     * Calcule les calories brûlées (kcal) en tenant compte du corps (poids, taille, âge, sexe),
     * du sport, de la distance parcourue, de la durée et de l'inclinaison.
     */
    public static int calculateCalories(int type, int durationSec, double distanceKm,
                                        double inclinePercent, int weightKg, int heightCm,
                                        int age, boolean isMale) {
        if (durationSec <= 0) {
            return 0;
        }
        double durationHours = durationSec / 3600.0;
        double speedKmh = distanceKm > 0 ? (distanceKm / durationHours) : 0.0;
        double met = calculateMet(type, speedKmh, inclinePercent);
        if (met <= 0.0) {
            return 0;
        }
        double bmrFactor = individualBmrFactor(weightKg, heightCm, age, isMale);
        double kcal = met * Math.max(30, weightKg) * durationHours * bmrFactor;
        return (int) Math.round(Math.max(0.0, kcal));
    }

    /**
     * Calories estimées pour les pas quotidiens hors séance structurée.
     */
    public static int calculateDailyStepCalories(int steps, int weightKg, int heightCm, int age, boolean isMale) {
        if (steps <= 0) {
            return 0;
        }
        double distanceKm = distanceKmFromSteps(steps, heightCm, isMale, TYPE_WALK, 4.8);
        int durationSec = (int) Math.round(distanceKm / 4.8 * 3600.0);
        return calculateCalories(TYPE_WALK, Math.max(1, durationSec), distanceKm, 0.0,
                weightKg, heightCm, age, isMale);
    }

    public static String formatSpeed(double speedKmh) {
        return String.format(Locale.FRANCE, "%.1f km/h", Math.max(0.0, speedKmh));
    }

    /**
     * Formate l'allure en min:sec /km (ex: 05:30 /km).
     */
    public static String formatPace(double speedKmh) {
        if (speedKmh < 0.5) {
            return "--:-- /km";
        }
        double minPerKm = 60.0 / speedKmh;
        int totalSec = (int) Math.round(minPerKm * 60.0);
        int min = totalSec / 60;
        int sec = totalSec % 60;
        return String.format(Locale.FRANCE, "%02d:%02d /km", min, sec);
    }
}
