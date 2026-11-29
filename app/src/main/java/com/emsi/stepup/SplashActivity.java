/*
 * Projet : Step Up
 * Fichier : SplashActivity.java
 * Description : Écran d'accueil de l'application StepUp (Strava-like)
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);
        setContentView(R.layout.activity_splash);

        findViewById(R.id.btnGetStarted).setOnClickListener(v -> {
            startActivity(new Intent(SplashActivity.this, RegisterActivity.class));
        });

        findViewById(R.id.layoutLoginLink).setOnClickListener(v -> {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
        });
    }
}
