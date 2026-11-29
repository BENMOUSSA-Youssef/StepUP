package com.emsi.stepup;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class FitnessCalculatorTest {

    @Test
    public void caloriesIncreaseWithWeightAndDuration() {
        int light = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_RUN, 1800, 5.0, 0.0, 55, 170, 25, true);
        int heavy = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_RUN, 1800, 5.0, 0.0, 90, 170, 25, true);
        assertTrue("Heavier user should burn more calories", heavy > light);

        int longer = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_RUN, 3600, 10.0, 0.0, 70, 175, 25, true);
        int shorter = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_RUN, 1800, 5.0, 0.0, 70, 175, 25, true);
        assertTrue("Longer run should burn roughly twice the calories", longer > shorter * 1.8);
    }

    @Test
    public void treadmillInclineIncreasesCalories() {
        int flat = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_TREADMILL, 1800, 4.0, 0.0, 70, 175, 25, true);
        int inclined = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_TREADMILL, 1800, 4.0, 8.0, 70, 175, 25, true);
        assertTrue("Incline should significantly increase treadmill calories", inclined > flat);
    }

    @Test
    public void cyclingHasZeroSteps() {
        int steps = FitnessCalculator.estimateStepsFromDistance(
                15.0, 175, true, FitnessCalculator.TYPE_BIKE, 20.0);
        assertEquals(0, steps);
        int kcal = FitnessCalculator.calculateCalories(
                FitnessCalculator.TYPE_BIKE, 3600, 20.0, 0.0, 75, 180, 28, true);
        assertTrue("Cycling 20km/h for 1h should burn > 400 kcal", kcal > 400);
    }

    @Test
    public void paceFormattingWorks() {
        assertEquals("06:00 /km", FitnessCalculator.formatPace(10.0));
        assertEquals("--:-- /km", FitnessCalculator.formatPace(0.0));
    }

    @Test
    public void routeSerializationRoundTrip() {
        List<double[]> original = Arrays.asList(
                new double[]{33.5731, -7.5898},
                new double[]{33.5750, -7.5875}
        );
        String serialized = Workout.serializeRoute(original);
        List<double[]> restored = Workout.deserializeRoute(serialized);
        assertEquals(2, restored.size());
        assertEquals(33.5731, restored.get(0)[0], 1e-5);
        assertEquals(-7.5875, restored.get(1)[1], 1e-5);
    }

    @Test
    public void addWorkoutUpdatesTodayDistanceAndCaloriesEvenForBike() {
        DayRecord before = DataStore.getTodayRecord();
        double distBefore = before.getDistanceKm();
        int calBefore = before.getCalories();

        Workout bike = DataStore.createWorkout(
                FitnessCalculator.TYPE_BIKE, 1800, 0, 9.0, 0.0,
                FitnessCalculator.MODE_GPS, null, DataStore.nowString());
        DataStore.addWorkout(bike);

        DayRecord after = DataStore.getTodayRecord();
        assertEquals(distBefore + 9.0, after.getDistanceKm(), 0.01);
        assertTrue(after.getCalories() > calBefore);
    }
}
