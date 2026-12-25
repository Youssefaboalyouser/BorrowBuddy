package com.borrowbuddy.app.utils;

import android.app.Activity;
import android.content.Intent;

public final class Navigation {

    private Navigation() {
    }

    /** Opens a screen and removes all earlier screens, so Back cannot return to them. */
    public static void openAsNewStart(Activity from, Class<?> target) {
        Intent intent = new Intent(from, target);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
