package com.borrowbuddy.app.utils;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.borrowbuddy.app.R;
import com.borrowbuddy.app.activities.BrowseItemsActivity;
import com.borrowbuddy.app.activities.HomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Shared setup for the 4-destination bottom navigation bar defined in the team plan:
 * Home, Browse, My Requests, and Profile.
 */
public final class BottomNavHelper {

    private BottomNavHelper() {
    }

    public static void setup(Activity activity, BottomNavigationView bottomNav, int selectedItemId) {
        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedItemId) {
                return true;
            }
            if (id == R.id.nav_home) {
                Intent intent = new Intent(activity, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
                return true;
            }
            if (id == R.id.nav_browse) {
                Intent intent = new Intent(activity, BrowseItemsActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
                return true;
            }
            if (id == R.id.nav_requests) {
                // TODO (Yasin): Launch MyRequestsActivity here once implemented.
                Toast.makeText(activity, R.string.nav_requests_soon, Toast.LENGTH_SHORT).show();
                return false;
            }
            if (id == R.id.nav_profile) {
                // TODO (Mariam): Launch ProfileActivity here once implemented.
                Toast.makeText(activity, R.string.nav_profile_soon, Toast.LENGTH_SHORT).show();
                return false;
            }
            return false;
        });
    }
}
