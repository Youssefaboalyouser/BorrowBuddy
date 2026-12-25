package com.borrowbuddy.app.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.utils.Constants;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/** Placeholder. Walid replaces the content with the real Home screen. */
public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        ScreenInsets.apply(findViewById(R.id.homeRoot));

        findViewById(R.id.buttonLogout).setOnClickListener(v -> logout());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Navigation.openAsNewStart(this, LoginActivity.class);
            return;
        }
        showName(user.getUid());
    }

    private void showName(String uid) {
        TextView textWelcome = findViewById(R.id.textWelcome);
        FirebaseFirestore.getInstance()
                .collection(Constants.USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(this, document -> {
                    String name = document.getString("fullName");
                    textWelcome.setText(name == null
                            ? getString(R.string.home_profile_missing)
                            : getString(R.string.home_welcome, name));
                })
                .addOnFailureListener(this, error -> textWelcome.setText(
                        getString(R.string.home_profile_error, error.getLocalizedMessage())));
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        Navigation.openAsNewStart(this, LoginActivity.class);
    }
}
