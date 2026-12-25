package com.borrowbuddy.app.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.utils.AuthErrors;
import com.borrowbuddy.app.utils.Constants;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SignUpActivity extends AppCompatActivity {

    private Button buttonCreateAccount;
    private View textGoToLogin;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);
        ScreenInsets.apply(findViewById(R.id.signUpRoot));

        buttonCreateAccount = findViewById(R.id.buttonCreateAccount);
        textGoToLogin = findViewById(R.id.textGoToLogin);
        progressBar = findViewById(R.id.progressBar);

        buttonCreateAccount.setOnClickListener(v -> createAccount());
        textGoToLogin.setOnClickListener(v -> finish());
    }

    private void createAccount() {
        String fullName = read(R.id.editFullName).trim();
        String email = read(R.id.editEmail).trim().toLowerCase(Locale.ROOT);
        String studentId = read(R.id.editStudentId).trim();
        String department = read(R.id.editDepartment).trim();
        String password = read(R.id.editPassword);
        String confirmPassword = read(R.id.editConfirmPassword);

        // "&" (not "&&") so that every field is checked and shows its own error.
        boolean valid = required(R.id.layoutFullName, fullName)
                & required(R.id.layoutEmail, email)
                & required(R.id.layoutStudentId, studentId)
                & required(R.id.layoutDepartment, department)
                & required(R.id.layoutPassword, password)
                & required(R.id.layoutConfirmPassword, confirmPassword);
        if (!valid) {
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError(R.id.layoutEmail, getString(R.string.error_email));
            return;
        }
        if (!isCollegeEmail(email)) {
            showError(R.id.layoutEmail,
                    getString(R.string.error_domain, Constants.ALLOWED_EMAIL_DOMAIN));
            return;
        }
        if (password.length() < 6) {
            showError(R.id.layoutPassword, getString(R.string.error_password_short));
            return;
        }
        if (!password.equals(confirmPassword)) {
            showError(R.id.layoutConfirmPassword, getString(R.string.error_password_match));
            return;
        }

        setLoading(true);
        FirebaseAuth.getInstance()
                .createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = task.getResult().getUser();
                        saveProfile(user, fullName, email, studentId, department);
                    } else {
                        setLoading(false);
                        Toast.makeText(this, AuthErrors.message(this, task.getException()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveProfile(FirebaseUser user, String fullName, String email,
                             String studentId, String department) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("fullName", fullName);
        profile.put("email", email);
        profile.put("studentId", studentId);
        profile.put("department", department);
        profile.put("role", Constants.ROLE_MEMBER);
        profile.put("photoUrl", "");
        profile.put("averageRating", 0.0);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference document = db.collection(Constants.USERS).document(user.getUid());

        // A transaction fails when there is no connection, instead of waiting forever.
        db.runTransaction(transaction -> {
                    transaction.set(document, profile);
                    return null;
                })
                .addOnSuccessListener(result -> {
                    Toast.makeText(this, R.string.account_created, Toast.LENGTH_SHORT).show();
                    Navigation.openAsNewStart(this, HomeActivity.class);
                })
                .addOnFailureListener(error -> removeAccount(user, error));
    }

    /** The profile was not saved, so delete the login too and let the user retry. */
    private void removeAccount(FirebaseUser user, Exception saveError) {
        user.delete().addOnCompleteListener(task -> {
            int message = R.string.error_profile_save;
            if (!task.isSuccessful()) {
                message = R.string.error_profile_cleanup;
                FirebaseAuth.getInstance().signOut();
            }
            setLoading(false);
            if (isFinishing() || isDestroyed()) {
                return;
            }
            new AlertDialog.Builder(this)
                    .setMessage(getString(message, saveError.getLocalizedMessage()))
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });
    }

    private boolean isCollegeEmail(String email) {
        String domain = email.substring(email.lastIndexOf('@') + 1);
        String allowed = Constants.ALLOWED_EMAIL_DOMAIN.toLowerCase(Locale.ROOT);
        return domain.equals(allowed) || domain.endsWith("." + allowed);
    }

    private String read(int editTextId) {
        TextInputEditText editText = findViewById(editTextId);
        return editText.getText().toString();
    }

    private boolean required(int layoutId, String value) {
        boolean filled = !value.isEmpty();
        showError(layoutId, filled ? null : getString(R.string.error_required));
        return filled;
    }

    private void showError(int layoutId, String message) {
        TextInputLayout layout = findViewById(layoutId);
        layout.setError(message);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonCreateAccount.setEnabled(!loading);
        textGoToLogin.setEnabled(!loading);
    }
}
