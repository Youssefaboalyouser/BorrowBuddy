package com.borrowbuddy.app.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.utils.Navigation;
import com.borrowbuddy.app.utils.ScreenInsets;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {

    private static final long DELAY_MS = 800;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openNextScreen = this::openNextScreen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        ScreenInsets.apply(findViewById(R.id.splashRoot));

        // True when google-services.json has not been added yet.
        if (FirebaseApp.getApps(this).isEmpty()) {
            findViewById(R.id.textSplashError).setVisibility(View.VISIBLE);
            return;
        }
        handler.postDelayed(openNextScreen, DELAY_MS);
    }

    private void openNextScreen() {
        boolean loggedIn = FirebaseAuth.getInstance().getCurrentUser() != null;
        Navigation.openAsNewStart(this, loggedIn ? HomeActivity.class : LoginActivity.class);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openNextScreen);
        super.onDestroy();
    }
}
