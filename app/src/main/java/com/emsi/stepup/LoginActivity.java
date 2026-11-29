/*
 * Projet : Step Up
 * Fichier : LoginActivity.java
 * Description : Interface de connexion de l'utilisateur
 * Responsable(s) :
 * - BENMOUSSA Youssef
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private CheckBox cbShowPassword;
    private Button btnLogin;
    private Button btnGoRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbShowPassword = findViewById(R.id.cbShowPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoRegister = findViewById(R.id.btnGoRegister);

        // Afficher / masquer le mot de passe
        cbShowPassword.setOnCheckedChangeListener((button, checked) -> {
            int variation = checked
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD;
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | variation);
            etPassword.setSelection(etPassword.getText().length());
        });

        btnLogin.setOnClickListener(v -> attemptLogin());

        btnGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.err_required));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.err_email));
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.err_required));
            return;
        }

        if (DataStore.login(email, password)) {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.putExtra(DataStore.EXTRA_USER, email);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, R.string.err_login, Toast.LENGTH_SHORT).show();
        }
    }
}
