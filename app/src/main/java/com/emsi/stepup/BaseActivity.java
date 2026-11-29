/*
 * Projet : Step Up
 * Fichier : BaseActivity.java
 * Description : Activité de base (Options Menu commun, bouton retour, déconnexion, à propos)
 * Responsable(s) :
 * - HAJIB Yassine
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);
    }

    /** Affiche la flèche de retour dans l'ActionBar. */
    protected void enableBack() {
        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // On masque l'action qui mène à l'écran déjà affiché
        menu.findItem(R.id.action_profile).setVisible(!(this instanceof ProfileActivity));
        menu.findItem(R.id.action_goals).setVisible(!(this instanceof GoalsActivity));
        menu.findItem(R.id.action_history).setVisible(!(this instanceof HistoryActivity));
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_profile) {
            openProfile();
            return true;
        } else if (id == R.id.action_goals) {
            openGoals();
            return true;
        } else if (id == R.id.action_history) {
            openHistory();
            return true;
        } else if (id == R.id.action_about) {
            showAbout();
            return true;
        } else if (id == R.id.action_logout) {
            confirmLogout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    protected void openProfile() {
        Intent intent = new Intent(this, ProfileActivity.class);
        intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
        startActivity(intent);
    }

    protected void openGoals() {
        Intent intent = new Intent(this, GoalsActivity.class);
        intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
        intent.putExtra(DataStore.EXTRA_GOAL, DataStore.goal);
        startActivity(intent);
    }

    protected void openHistory() {
        Intent intent = new Intent(this, HistoryActivity.class);
        intent.putExtra(DataStore.EXTRA_USER, DataStore.currentUser);
        intent.putExtra(DataStore.EXTRA_DATE, DataStore.todayString());
        startActivity(intent);
    }

    protected void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_msg)
                .setPositiveButton(R.string.btn_ok, null)
                .show();
    }

    /** Demande confirmation puis retourne à l'écran de connexion. */
    protected void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_msg)
                .setPositiveButton(R.string.btn_yes, (dialog, which) -> {
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }
}
