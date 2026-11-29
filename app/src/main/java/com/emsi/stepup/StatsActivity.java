/*
 * Projet : Step Up
 * Fichier : StatsActivity.java
 * Description : Statistiques et graphiques Material 3 (pas, distance, calories + répartition par sport)
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.List;

public class StatsActivity extends BaseActivity {

    private static final int[] DAY_PERCENT = {0, 0, 2, 8, 14, 10, 12, 12, 10, 14, 12, 6};

    private static final int METRIC_STEPS = 0;
    private static final int METRIC_DISTANCE = 1;
    private static final int METRIC_CALORIES = 2;

    private MaterialButtonToggleGroup togglePeriod;
    private MaterialButtonToggleGroup toggleMetric;
    private CompoundButton cbGoalLine;
    private BarChartView chart;
    private TextView tvChartTitle;
    private TextView tvTotal;
    private TextView tvAverage;
    private TextView tvBest;
    private TextView tvTrend;
    private TextView tvSportBreakdown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        enableBack();

        togglePeriod = findViewById(R.id.togglePeriod);
        toggleMetric = findViewById(R.id.toggleMetric);
        cbGoalLine = findViewById(R.id.cbGoalLine);
        chart = findViewById(R.id.chart);
        tvChartTitle = findViewById(R.id.tvChartTitle);
        tvTotal = findViewById(R.id.tvTotal);
        tvAverage = findViewById(R.id.tvAverage);
        tvBest = findViewById(R.id.tvBest);
        tvTrend = findViewById(R.id.tvTrend);
        tvSportBreakdown = findViewById(R.id.tvSportBreakdown);
        Button btnHistory = findViewById(R.id.btnHistory);

        String period = getIntent().getStringExtra(DataStore.EXTRA_PERIOD);
        if ("day".equals(period)) {
            togglePeriod.check(R.id.btnPeriodDay);
        } else if ("month".equals(period)) {
            togglePeriod.check(R.id.btnPeriodMonth);
        } else {
            togglePeriod.check(R.id.btnPeriodWeek);
        }

        togglePeriod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                refresh();
            }
        });
        toggleMetric.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                refresh();
            }
        });
        cbGoalLine.setOnCheckedChangeListener((button, checked) -> refresh());

        btnHistory.setOnClickListener(v -> {
            Intent intent = new Intent(this, HistoryActivity.class);
            intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
            intent.putExtra(DataStore.EXTRA_DATE, DataStore.todayString());
            startActivity(intent);
        });

        setupBottomNavigation();
        refresh();
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav == null) return;
        bottomNav.setSelectedItemId(R.id.nav_stats);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_stats) {
                return true;
            } else if (id == R.id.nav_home) {
                Intent intent = new Intent(this, HomeActivity.class);
                startActivity(intent);
                finish();
                return false;
            } else if (id == R.id.nav_history) {
                Intent intent = new Intent(this, HistoryActivity.class);
                startActivity(intent);
                finish();
                return false;
            } else if (id == R.id.nav_profile) {
                Intent intent = new Intent(this, ProfileActivity.class);
                startActivity(intent);
                finish();
                return false;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private int selectedMetric() {
        int checked = toggleMetric.getCheckedButtonId();
        if (checked == R.id.btnMetricDistance) {
            return METRIC_DISTANCE;
        }
        if (checked == R.id.btnMetricCalories) {
            return METRIC_CALORIES;
        }
        return METRIC_STEPS;
    }

    private void refresh() {
        int checked = togglePeriod.getCheckedButtonId();
        boolean isDay = checked == R.id.btnPeriodDay;
        boolean isWeek = checked == R.id.btnPeriodWeek;
        int metric = selectedMetric();

        float[] values;
        String[] labels;
        String[] details;

        if (isDay) {
            DayRecord today = DataStore.getTodayRecord();
            double baseTotal = (metric == METRIC_DISTANCE) ? today.getDistanceKm()
                    : (metric == METRIC_CALORIES ? today.getCalories() : today.getSteps());
            int n = DAY_PERCENT.length;
            values = new float[n];
            labels = new String[n];
            details = new String[n];
            for (int i = 0; i < n; i++) {
                values[i] = (float) (baseTotal * DAY_PERCENT[i] / 100.0);
                labels[i] = String.valueOf(i * 2);
                details[i] = (i * 2) + "h-" + (i * 2 + 2) + "h";
            }
        } else {
            List<DayRecord> list = DataStore.days;
            int wanted = isWeek ? 7 : 30;
            int start = Math.max(0, list.size() - wanted);
            int n = list.size() - start;
            values = new float[n];
            labels = new String[n];
            details = new String[n];
            for (int i = 0; i < n; i++) {
                DayRecord d = list.get(start + i);
                if (metric == METRIC_DISTANCE) {
                    values[i] = (float) d.getDistanceKm();
                } else if (metric == METRIC_CALORIES) {
                    values[i] = d.getCalories();
                } else {
                    values[i] = d.getSteps();
                }
                labels[i] = isWeek ? d.getDayName() : d.getShortDate();
                details[i] = d.getShortDate();
            }
        }

        boolean showGoal = !isDay && metric == METRIC_STEPS;
        cbGoalLine.setEnabled(showGoal);
        float goalLine = (cbGoalLine.isChecked() && showGoal) ? DataStore.goal : 0f;

        tvChartTitle.setText(resolveChartTitle(isDay, isWeek, metric));
        chart.setData(values, labels, goalLine);
        computeStats(values, details, metric);
        refreshSportBreakdown();
    }

    private int resolveChartTitle(boolean isDay, boolean isWeek, int metric) {
        if (metric == METRIC_DISTANCE) {
            return isDay ? R.string.metric_distance
                    : (isWeek ? R.string.chart_title_distance_week : R.string.chart_title_distance_month);
        }
        if (metric == METRIC_CALORIES) {
            return isDay ? R.string.metric_calories
                    : (isWeek ? R.string.chart_title_calories_week : R.string.chart_title_calories_month);
        }
        return isDay ? R.string.chart_title_day
                : (isWeek ? R.string.chart_title_week : R.string.chart_title_month);
    }

    private void computeStats(float[] values, String[] details, int metric) {
        int n = values.length;
        if (n == 0) {
            return;
        }

        float total = 0;
        int bestIndex = 0;
        for (int i = 0; i < n; i++) {
            total += values[i];
            if (values[i] > values[bestIndex]) {
                bestIndex = i;
            }
        }

        int half = n / 2;
        float firstSum = 0;
        float secondSum = 0;
        for (int i = 0; i < n; i++) {
            if (i < half) {
                firstSum += values[i];
            } else {
                secondSum += values[i];
            }
        }
        float firstAvg = half > 0 ? firstSum / half : 0;
        float secondAvg = secondSum / (n - half);
        int percent = Math.round((secondAvg - firstAvg) * 100f / Math.max(firstAvg, 0.1f));

        if (metric == METRIC_DISTANCE) {
            tvTotal.setText(getString(R.string.km_value, total));
            tvAverage.setText(getString(R.string.km_value, total / n));
            tvBest.setText(getString(R.string.best_value_km, details[bestIndex], values[bestIndex]));
        } else if (metric == METRIC_CALORIES) {
            tvTotal.setText(getString(R.string.kcal_value, Math.round(total)));
            tvAverage.setText(getString(R.string.kcal_value, Math.round(total / n)));
            tvBest.setText(getString(R.string.best_value_kcal, details[bestIndex], Math.round(values[bestIndex])));
        } else {
            tvTotal.setText(getString(R.string.steps_value, Math.round(total)));
            tvAverage.setText(getString(R.string.steps_value, Math.round(total / n)));
            tvBest.setText(getString(R.string.best_value, details[bestIndex], Math.round(values[bestIndex])));
        }

        if (percent >= 3) {
            tvTrend.setText(getString(R.string.trend_up, percent));
        } else if (percent <= -3) {
            tvTrend.setText(getString(R.string.trend_down, percent));
        } else {
            tvTrend.setText(R.string.trend_stable);
        }
    }

    private void refreshSportBreakdown() {
        String[] types = getResources().getStringArray(R.array.workout_types);
        int[] counts = new int[types.length];
        double[] dists = new double[types.length];
        int[] kcals = new int[types.length];

        for (Workout w : DataStore.workouts) {
            int t = w.getType();
            if (t >= 0 && t < types.length) {
                counts[t]++;
                dists[t] += w.getDistanceKm();
                kcals[t] += w.getCalories();
            }
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(types[i]).append(" : ")
                    .append(getString(R.string.sport_breakdown_row, counts[i], dists[i], kcals[i]));
        }
        tvSportBreakdown.setText(sb.toString());
    }
}
