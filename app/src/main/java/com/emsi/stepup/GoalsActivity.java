/*
 * Projet : Step Up
 * Fichier : GoalsActivity.java
 * Description : Définition de l'objectif quotidien de pas (Material 3 Slider) et du rappel
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.slider.Slider;

import java.util.Locale;

public class GoalsActivity extends BaseActivity {

    private static final int MIN_GOAL = 2000;
    private static final int MAX_GOAL = 20000;

    private TextView tvGoalValue;
    private TextView tvLevel;
    private TextView tvReminderTime;
    private Slider sbGoal;
    private CompoundButton cbReminder;
    private Button btnPickTime;

    private int goal;
    private int hour = 8;
    private int minute = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_goals);
        enableBack();

        TextView tvCurrentGoal = findViewById(R.id.tvCurrentGoal);
        tvGoalValue = findViewById(R.id.tvGoalValue);
        tvLevel = findViewById(R.id.tvLevel);
        tvReminderTime = findViewById(R.id.tvReminderTime);
        sbGoal = findViewById(R.id.sbGoal);
        cbReminder = findViewById(R.id.cbReminder);
        btnPickTime = findViewById(R.id.btnPickTime);
        Button btnSave = findViewById(R.id.btnSaveGoal);

        goal = getIntent().getIntExtra(DataStore.EXTRA_GOAL, DataStore.goal);
        goal = Math.max(MIN_GOAL, Math.min(MAX_GOAL, (goal / 500) * 500));
        tvCurrentGoal.setText(getString(R.string.current_goal_line, goal));

        sbGoal.setValue(goal);
        updateGoalTexts();

        sbGoal.addOnChangeListener((slider, value, fromUser) -> {
            goal = Math.round(value);
            updateGoalTexts();
        });

        String[] parts = DataStore.reminderTime.split(":");
        hour = Integer.parseInt(parts[0]);
        minute = Integer.parseInt(parts[1]);
        cbReminder.setChecked(DataStore.reminderEnabled);
        updateReminderUI();

        cbReminder.setOnCheckedChangeListener((button, checked) -> updateReminderUI());
        btnPickTime.setOnClickListener(v -> showTimePicker());
        btnSave.setOnClickListener(v -> saveGoal());
    }

    private void updateGoalTexts() {
        tvGoalValue.setText(getString(R.string.goal_value, goal));
        if (goal < 6000) {
            tvLevel.setText(R.string.level_easy);
        } else if (goal < 10000) {
            tvLevel.setText(R.string.level_moderate);
        } else {
            tvLevel.setText(R.string.level_ambitious);
        }
    }

    private void updateReminderUI() {
        boolean enabled = cbReminder.isChecked();
        btnPickTime.setEnabled(enabled);
        tvReminderTime.setAlpha(enabled ? 1f : 0.4f);
        tvReminderTime.setText(getString(R.string.reminder_time,
                String.format(Locale.FRANCE, "%02d:%02d", hour, minute)));
    }

    private void showTimePicker() {
        new TimePickerDialog(this, (view, selectedHour, selectedMinute) -> {
            hour = selectedHour;
            minute = selectedMinute;
            updateReminderUI();
        }, hour, minute, true).show();
    }

    private void saveGoal() {
        boolean enabled = cbReminder.isChecked();
        String time = String.format(Locale.FRANCE, "%02d:%02d", hour, minute);
        DataStore.saveGoals(goal, enabled, time);

        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
        intent.putExtra(DataStore.EXTRA_GOAL, goal);
        Toast.makeText(this, R.string.toast_goal_saved, Toast.LENGTH_SHORT).show();
        startActivity(intent);
        finish();
    }
}
