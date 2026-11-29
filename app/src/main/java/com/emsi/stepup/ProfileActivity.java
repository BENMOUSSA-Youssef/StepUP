/*
 * Projet : Step Up
 * Fichier : ProfileActivity.java
 * Description : Interface du profil utilisateur — photo de profil, stats, édition
 * Responsable(s) :
 * - BENMOUSSA Youssef
 */
package com.emsi.stepup;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ProfileActivity extends BaseActivity {

    private static final String PREFS_PHOTO = "stepup_prefs";
    private static final String KEY_PHOTO_URI = "profile_photo_uri";

    private TextView tvProfileAvatarInitial;
    private ImageView ivProfilePhoto;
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

    // Launcher pour le picker de photo de la galerie
    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    // Persiste la permission de lecture de l'URI
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    savePhotoUri(uri.toString());
                    showPhoto(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        enableBack();

        tvProfileAvatarInitial = findViewById(R.id.tvProfileAvatarInitial);
        ivProfilePhoto          = findViewById(R.id.ivProfilePhoto);
        tvProfileName           = findViewById(R.id.tvProfileName);
        tvProfileEmail          = findViewById(R.id.tvProfileEmail);
        tvDisplayWeight         = findViewById(R.id.tvDisplayWeight);
        tvDisplayHeight         = findViewById(R.id.tvDisplayHeight);
        tvDisplayAge            = findViewById(R.id.tvDisplayAge);
        tvProfileGoalSteps      = findViewById(R.id.tvProfileGoalSteps);

        etAge    = findViewById(R.id.etAge);
        etHeight = findViewById(R.id.etHeight);
        etWeight = findViewById(R.id.etWeight);
        rbMale   = findViewById(R.id.rbProfileMale);
        rbFemale = findViewById(R.id.rbProfileFemale);
        spLevel  = findViewById(R.id.spLevel);
        Button btnSave = findViewById(R.id.btnSave);

        // Spinner niveau d'activité
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.activity_levels, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLevel.setAdapter(adapter);

        updateProfileUI(adapter);
        loadSavedPhoto();

        // Clic sur l'avatar → ouvre la galerie
        FrameLayout layoutAvatar = findViewById(R.id.layoutAvatar);
        if (layoutAvatar != null) {
            layoutAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        }

        btnSave.setOnClickListener(v -> saveProfile());
        findViewById(R.id.cardProfileGoals).setOnClickListener(v -> openGoals());
        findViewById(R.id.rowMenuHistory).setOnClickListener(v -> openHistory());
        findViewById(R.id.btnLogoutRow).setOnClickListener(v -> confirmLogout());

        setupBottomNavigation();
    }

    // ─── Photo de profil ───────────────────────────────────────────────────────

    /** Charge la photo sauvegardée depuis les préférences, si disponible. */
    private void loadSavedPhoto() {
        SharedPreferences prefs = getSharedPreferences(PREFS_PHOTO, MODE_PRIVATE);
        String uriStr = prefs.getString(KEY_PHOTO_URI, null);
        if (uriStr != null) {
            try {
                showPhoto(Uri.parse(uriStr));
            } catch (Exception e) {
                // URI invalide ou permission révoquée — on ignore
                prefs.edit().remove(KEY_PHOTO_URI).apply();
            }
        }
    }

    /** Affiche la photo dans l'ImageView et masque l'initiale. */
    private void showPhoto(Uri uri) {
        ivProfilePhoto.setImageURI(uri);
        ivProfilePhoto.setVisibility(android.view.View.VISIBLE);
        tvProfileAvatarInitial.setVisibility(android.view.View.GONE);
    }

    /** Sauvegarde l'URI de la photo dans les préférences. */
    private void savePhotoUri(String uri) {
        getSharedPreferences(PREFS_PHOTO, MODE_PRIVATE)
                .edit()
                .putString(KEY_PHOTO_URI, uri)
                .apply();
    }

    // ─── UI ───────────────────────────────────────────────────────────────────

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

    // ─── Navigation ───────────────────────────────────────────────────────────

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav == null) return;
        bottomNav.setSelectedItemId(R.id.nav_profile);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                return true;
            } else if (id == R.id.nav_home) {
                startActivity(new Intent(this, HomeActivity.class));
                finish();
                return false;
            } else if (id == R.id.nav_stats) {
                startActivity(new Intent(this, StatsActivity.class));
                finish();
                return false;
            } else if (id == R.id.nav_history) {
                startActivity(new Intent(this, HistoryActivity.class));
                finish();
                return false;
            }
            return false;
        });
    }

    // ─── Sauvegarde profil ────────────────────────────────────────────────────

    private void saveProfile() {
        int age    = parse(etAge);
        int height = parse(etHeight);
        int weight = parse(etWeight);
        boolean isMale = rbMale.isChecked();
        int level = spLevel.getSelectedItemPosition();

        if (age < 10 || age > 100) { etAge.setError(getString(R.string.err_age)); return; }
        if (height < 100 || height > 250) { etHeight.setError(getString(R.string.err_height)); return; }
        if (weight < 30 || weight > 250) { etWeight.setError(getString(R.string.err_weight)); return; }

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
