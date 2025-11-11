package com.larrymwanamwale.ledger;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseUser;
import com.larrymwanamwale.ledger.util.FirebaseAuthManager;

public class SignInActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        applySavedThemeMode();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);

        // If already signed in, skip to main
        FirebaseUser user = FirebaseAuthManager.currentUser();
        if (user != null) {
            goToMain();
            return;
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        Button btnSignIn = findViewById(R.id.btnSignIn);
        TextView tvGoToSignUp = findViewById(R.id.tvGoToSignUp);
        progressBar = findViewById(R.id.progressBar);

        btnSignIn.setOnClickListener(v -> doSignIn());
        tvGoToSignUp.setOnClickListener(v -> startActivity(new Intent(this, SignUpActivity.class)));
    }

    private void doSignIn() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        setLoading(true);
        FirebaseAuthManager.signInWithEmail(email, password, new FirebaseAuthManager.Callback() {
            @Override
            public void onSuccess(FirebaseUser user) {
                setLoading(false);
                goToMain();
            }

            @Override
            public void onError(Exception e) {
                setLoading(false);
                Toast.makeText(SignInActivity.this, e != null ? e.getMessage() : "Sign-in failed", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void goToMain() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    // Theme helper (copied from MainActivity for consistency)
    private void applySavedThemeMode() {
        SharedPreferences prefs = getSharedPreferences("ledger_prefs", MODE_PRIVATE);
        int saved = prefs.getInt("theme_mode", 0); // default Dynamic
        int nightMode;
        if (saved == 1) {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO; // Light
        } else if (saved == 2) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES; // Dark
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM; // Dynamic
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }
}
