package com.borrowbuddy.app.utils;

/** Values shared by the whole team. Change them here only. */
public final class Constants {

    /**
     * Only emails from this domain (or its sub-domains) can sign up.
     * This is a basic check. It does NOT prove that someone is a student.
     */
    public static final String ALLOWED_EMAIL_DOMAIN = "stud.fci-cu.edu.eg";

    // Firestore collection names
    public static final String USERS = "users";
    public static final String ITEMS = "items";
    public static final String BORROW_REQUESTS = "borrowRequests";
    public static final String COMMUNITIES = "communities";
    public static final String NOTIFICATIONS = "notifications";
    public static final String REVIEWS = "reviews";

    public static final String ROLE_MEMBER = "MEMBER";

    private Constants() {
    }
}
