/*
 * Projet : Step Up
 * Fichier : StatsActivity.java
 * Description : Statistiques et graphique (jour, semaine, mois), moyenne, meilleur moment, tendance
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.util.List;

public class StatsActivity extends BaseActivity {

    // Répartition fictive des pas de la journée sur 12 tranches de 2 heures (en %)
    private static final int[] DAY_PERCENT = {0, 0, 2, 8, 14, 10, 12, 12, 10, 14, 12, 6};

    private RadioGroup rgPeriod;
    private CheckBox cbGoalLine;
    private BarChartView chart;
    private TextView tvChartTitle;
    private TextView tvTotal;
    private TextView tvAverage;
    private TextView tvBest;
    private TextView tvTrend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        enableBack();

        rgPeriod = findViewById(R.id.rgPeriod);
        cbGoalLine = findViewById(R.id.cbGoalLine);
        chart = findViewById(R.id.chart);
        tvChartTitle = findViewById(R.id.tvChartTitle);
        tvTotal = findViewById(R.id.tvTotal);
        tvAverage = findViewById(R.id.tvAverage);
        tvBest = findViewById(R.id.tvBest);
        tvTrend = findViewById(R.id.tvTrend);
        Button btnHistory = findViewById(R.id.btnHistory);

        // Période reçue par Intent (getStringExtra)
        String period = getIntent().getStringExtra(DataStore.EXTRA_PERIOD);
        if ("day".equals(period)) {
            rgPeriod.check(R.id.rbDay);
        } else if ("month".equals(period)) {
            rgPeriod.check(R.id.rbMonth);
        } else {
            rgPeriod.check(R.id.rbWeek);
        }

        rgPeriod.setOnCheckedChangeListener((group, checkedId) -> refresh());
        cbGoalLine.setOnCheckedChangeListener((button, checked) -> refresh());

        btnHistory.setOnClickListener(v -> {
            Intent intent = new Intent(this, HistoryActivity.class);
            intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
            intent.putExtra(DataStore.EXTRA_DATE, DataStore.todayString());
            startActivity(intent);
        });

        refresh();
    }

    private void refresh() {
        int checked = rgPeriod.getCheckedRadioButtonId();
        boolean isDay = checked == R.id.rbDay;

        float[] values;
        String[] labels;
        String[] details;   // libellés utilisés pour "meilleur moment"
        int titleRes;

        if (isDay) {
            int n = DAY_PERCENT.length;
            values = new float[n];
            labels = new String[n];
            details = new String[n];
            for (int i = 0; i < n; i++) {
                values[i] = DataStore.todaySteps * DAY_PERCENT[i] / 100f;
                labels[i] = String.valueOf(i * 2);
                details[i] = (i * 2) + "h-" + (i * 2 + 2) + "h";
            }
            titleRes = R.string.chart_title_day;
        } else {
            List<DayRecord> list = DataStore.days;
            int wanted = checked == R.id.rbWeek ? 7 : 30;
            int start = Math.max(0, list.size() - wanted);
            int n = list.size() - start;
            values = new float[n];
            labels = new String[n];
            details = new String[n];
            for (int i = 0; i < n; i++) {
                DayRecord d = list.get(start + i);
                values[i] = d.getSteps();
                labels[i] = (checked == R.id.rbWeek) ? d.getDayName() : d.getShortDate();
                details[i] = d.getShortDate();
            }
            titleRes = checked == R.id.rbWeek ? R.string.chart_title_week : R.string.chart_title_month;
        }

        cbGoalLine.setEnabled(!isDay);
        float goalLine = (cbGoalLine.isChecked() && !isDay) ? DataStore.goal : 0f;

        tvChartTitle.setText(titleRes);
        chart.setData(values, labels, goalLine);
        computeStats(values, details);
    }

    private void computeStats(float[] values, String[] details) {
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

        // Tendance : moyenne de la 2e moitié comparée à celle de la 1re moitié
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
        int percent = Math.round((secondAvg - firstAvg) * 100f / Math.max(firstAvg, 1f));

        tvTotal.setText(getString(R.string.steps_value, Math.round(total)));
        tvAverage.setText(getString(R.string.steps_value, Math.round(total / n)));
        tvBest.setText(getString(R.string.best_value, details[bestIndex], Math.round(values[bestIndex])));

        if (percent >= 3) {
            tvTrend.setText(getString(R.string.trend_up, percent));
        } else if (percent <= -3) {
            tvTrend.setText(getString(R.string.trend_down, percent));
        } else {
            tvTrend.setText(R.string.trend_stable);
        }
    }
}
