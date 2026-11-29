/*
 * Projet : Step Up
 * Fichier : ProfileActivity.java
 * Description : Interface du profil utilisateur sombre fidèle à la maquette StepUp (Strava-like)
 * Responsable(s) :
 * - BENMOUSSA Youssef
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ProfileActivity extends BaseActivity {

    private TextView tvProfileAvatarInitial;
    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvDisplayWeight;
    private TextView tvDisplayHeight;
    private TextView tvDisplayAge;
    private TextView tvProfileGoalSteps;

    private EditText etAge;
    private EditText etHeight;
    private EditText etWeight;
    private RadioButton rbMale;
    private RadioButton rbFemale;
    private Spinner spLevel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        enableBack();

        tvProfileAvatarInitial = findViewById(R.id.tvProfileAvatarInitial);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvDisplayWeight = findViewById(R.id.tvDisplayWeight);
        tvDisplayHeight = findViewById(R.id.tvDisplayHeight);
        tvDisplayAge = findViewById(R.id.tvDisplayAge);
        tvProfileGoalSteps = findViewById(R.id.tvProfileGoalSteps);

        etAge = findViewById(R.id.etAge);
        etHeight = findViewById(R.id.etHeight);
        etWeight = findViewById(R.id.etWeight);
        rbMale = findViewById(R.id.rbProfileMale);
        rbFemale = findViewById(R.id.rbProfileFemale);
        spLevel = findViewById(R.id.spLevel);
        Button btnSave = findViewById(R.id.btnSave);

        // Spinner + ArrayAdapter pour niveau d'activité
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.activity_levels, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLevel.setAdapter(adapter);

        updateProfileUI(adapter);

        btnSave.setOnClickListener(v -> saveProfile());

        findViewById(R.id.cardProfileGoals).setOnClickListener(v -> openGoals());
        findViewById(R.id.rowMenuHistory).setOnClickListener(v -> openHistory());
        findViewById(R.id.btnLogoutRow).setOnClickListener(v -> confirmLogout());

        setupBottomNavigation();
    }

    private void updateProfileUI(ArrayAdapter<CharSequence> adapter) {
        String name = (DataStore.currentName != null && !DataStore.currentName.isEmpty())
                ? DataStore.currentName : "Sportif";
        tvProfileName.setText(name);
        tvProfileAvatarInitial.setText(name.substring(0, 1).toUpperCase());
        tvProfileEmail.setText(DataStore.currentUser != null ? DataStore.currentUser : "demo@stepup.ma");

        tvDisplayWeight.setText(DataStore.weightKg + " kg");
        tvDisplayHeight.setText(DataStore.heightCm + " cm");
        tvDisplayAge.setText(DataStore.age + " ans");
        tvProfileGoalSteps.setText("Objectif : " + String.format("%,d", DataStore.goal).replace(',', ' ') + " pas / jour");

        etAge.setText(String.valueOf(DataStore.age));
        etHeight.setText(String.valueOf(DataStore.heightCm));
        etWeight.setText(String.valueOf(DataStore.weightKg));
        rbMale.setChecked(DataStore.isMale);
        rbFemale.setChecked(!DataStore.isMale);
        if (adapter != null && DataStore.activityLevel >= 0 && DataStore.activityLevel < adapter.getCount()) {
            spLevel.setSelection(DataStore.activityLevel);
        }
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav == null) return;
        bottomNav.setSelectedItemId(R.id.nav_profile);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                return true;
            } else if (id == R.id.nav_home) {
                Intent intent = new Intent(this, HomeActivity.class);
                startActivity(intent);
                finish();
                return false;
            } else if (id == R.id.nav_stats) {
                Intent intent = new Intent(this, StatsActivity.class);
                startActivity(intent);
                finish();
                return false;
            } else if (id == R.id.nav_history) {
                Intent intent = new Intent(this, HistoryActivity.class);
                startActivity(intent);
                finish();
                return false;
            }
            return false;
        });
    }

    private void saveProfile() {
        int age = parse(etAge);
        int height = parse(etHeight);
        int weight = parse(etWeight);
        boolean isMale = rbMale.isChecked();
        int level = spLevel.getSelectedItemPosition();

        if (age < 10 || age > 100) {
            etAge.setError(getString(R.string.err_age));
            return;
        }
        if (height < 100 || height > 250) {
            etHeight.setError(getString(R.string.err_height));
            return;
        }
        if (weight < 30 || weight > 250) {
            etWeight.setError(getString(R.string.err_weight));
            return;
        }

        DataStore.saveCurrentUserProfile(age, height, weight, isMale, level);

        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
        intent.putExtra(DataStore.EXTRA_AGE, age);
        intent.putExtra(DataStore.EXTRA_HEIGHT, height);
        intent.putExtra(DataStore.EXTRA_WEIGHT, weight);
        intent.putExtra(DataStore.EXTRA_IS_MALE, isMale);
        intent.putExtra(DataStore.EXTRA_ACTIVITY_LEVEL, level);
        Toast.makeText(this, R.string.toast_profile_saved, Toast.LENGTH_SHORT).show();
        startActivity(intent);
        finish();
    }

    private int parse(EditText editText) {
        try {
            return Integer.parseInt(editText.getText().toString().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
