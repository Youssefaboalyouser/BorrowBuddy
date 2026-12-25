package com.borrowbuddy.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.utils.AuthErrors;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout layoutEmail;
    private TextInputLayout layoutPassword;
    private TextInputEditText editEmail;
    private TextInputEditText editPassword;
    private Button buttonLogin;
    private View textGoToSignUp;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        ScreenInsets.apply(findViewById(R.id.loginRoot));

        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPassword = findViewById(R.id.layoutPassword);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        textGoToSignUp = findViewById(R.id.textGoToSignUp);
        progressBar = findViewById(R.id.progressBar);

        buttonLogin.setOnClickListener(v -> login());
        textGoToSignUp.setOnClickListener(
                v -> startActivity(new Intent(this, SignUpActivity.class)));
    }

    private void login() {
        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString();

        layoutEmail.setError(null);
        layoutPassword.setError(null);

        boolean valid = true;
        if (email.isEmpty()) {
            layoutEmail.setError(getString(R.string.error_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError(getString(R.string.error_email));
            valid = false;
        }
        if (password.isEmpty()) {
            layoutPassword.setError(getString(R.string.error_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Navigation.openAsNewStart(this, HomeActivity.class);
                    } else {
                        setLoading(false);
                        Toast.makeText(this, AuthErrors.message(this, task.getException()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonLogin.setEnabled(!loading);
        textGoToSignUp.setEnabled(!loading);
    }
}
