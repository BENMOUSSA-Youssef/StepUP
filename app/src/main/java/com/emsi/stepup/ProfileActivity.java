/*
 * Projet : Step Up
 * Fichier : ProfileActivity.java
 * Description : Interface du profil utilisateur (âge, taille, poids, niveau d'activité)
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

public class ProfileActivity extends BaseActivity {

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

        TextView tvEmail = findViewById(R.id.tvProfileEmail);
        etAge = findViewById(R.id.etAge);
        etHeight = findViewById(R.id.etHeight);
        etWeight = findViewById(R.id.etWeight);
        rbMale = findViewById(R.id.rbProfileMale);
        rbFemale = findViewById(R.id.rbProfileFemale);
        spLevel = findViewById(R.id.spLevel);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnLogout = findViewById(R.id.btnLogout);

        // Identifiant reçu par Intent (getStringExtra)
        String user = getIntent().getStringExtra(DataStore.EXTRA_USER);
        tvEmail.setText(user != null ? user : DataStore.currentUser);

        // Spinner + ArrayAdapter
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.activity_levels, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLevel.setAdapter(adapter);

        etAge.setText(String.valueOf(DataStore.age));
        etHeight.setText(String.valueOf(DataStore.heightCm));
        etWeight.setText(String.valueOf(DataStore.weightKg));
        rbMale.setChecked(DataStore.isMale);
        rbFemale.setChecked(!DataStore.isMale);
        if (DataStore.activityLevel >= 0 && DataStore.activityLevel < adapter.getCount()) {
            spLevel.setSelection(DataStore.activityLevel);
        }

        btnSave.setOnClickListener(v -> saveProfile());
        btnLogout.setOnClickListener(v -> confirmLogout());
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

        // Les valeurs sont transmises à HomeActivity qui les applique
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
