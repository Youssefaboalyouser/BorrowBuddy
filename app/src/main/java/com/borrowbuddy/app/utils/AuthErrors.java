package com.borrowbuddy.app.utils;

import android.content.Context;

import com.borrowbuddy.app.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

/** Turns Firebase errors into messages a user can understand. */
public final class AuthErrors {

    private AuthErrors() {
    }

    public static String message(Context context, Exception error) {
        if (error instanceof FirebaseNetworkException) {
            return context.getString(R.string.error_network);
        }
        if (error instanceof FirebaseTooManyRequestsException) {
            return context.getString(R.string.error_too_many);
        }
        if (error instanceof FirebaseAuthUserCollisionException) {
            return context.getString(R.string.error_email_used);
        }
        // Check this before InvalidCredentials: it is a more specific kind of it.
        if (error instanceof FirebaseAuthWeakPasswordException) {
            return context.getString(R.string.error_weak_password);
        }
        if (error instanceof FirebaseAuthInvalidCredentialsException
                || error instanceof FirebaseAuthInvalidUserException) {
            return context.getString(R.string.error_wrong_login);
        }
        String detail = error == null ? "" : error.getLocalizedMessage();
        return context.getString(R.string.error_unknown, detail);
    }
}
