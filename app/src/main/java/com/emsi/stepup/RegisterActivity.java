/*
 * Projet : Step Up
 * Fichier : RegisterActivity.java
 * Description : Interface de création de compte
 * Responsable(s) :
 * - BENMOUSSA Youssef
 */
package com.emsi.stepup;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private EditText etName;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etConfirm;
    private RadioButton rbMale;
    private CheckBox cbTerms;
    private Button btnRegister;
    private Button btnHaveAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);
        setContentView(R.layout.activity_register);

        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
        }

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        rbMale = findViewById(R.id.rbMale);
        cbTerms = findViewById(R.id.cbTerms);
        btnRegister = findViewById(R.id.btnRegister);
        btnHaveAccount = findViewById(R.id.btnHaveAccount);

        btnRegister.setOnClickListener(v -> attemptRegister());
        btnHaveAccount.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();

        if (name.isEmpty()) {
            etName.setError(getString(R.string.err_required));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.err_email));
            return;
        }
        if (password.length() < 4) {
            etPassword.setError(getString(R.string.err_password_short));
            return;
        }
        if (!password.equals(confirm)) {
            etConfirm.setError(getString(R.string.err_password_mismatch));
            return;
        }
        if (!cbTerms.isChecked()) {
            Toast.makeText(this, R.string.err_terms, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean isMale = rbMale == null || rbMale.isChecked();
        if (!DataStore.register(name, email, password, isMale)) {
            etEmail.setError(getString(R.string.err_user_exists));
            return;
        }

        Toast.makeText(this, R.string.toast_welcome, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, ProfileActivity.class);
        intent.putExtra(DataStore.EXTRA_USER, email);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
