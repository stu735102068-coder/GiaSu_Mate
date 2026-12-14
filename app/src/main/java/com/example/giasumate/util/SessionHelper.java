package com.example.giasumate.util;

import android.content.Context;

import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Tutor;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public final class SessionHelper {

    private static final String PREFS_NAME = "GiaSuMateSession";

    private SessionHelper() {
    }

    public static String getFirebaseUid(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) return user.getUid();
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString("firebase_uid", null);
    }

    public static Tutor getCurrentTutor(Context context, DatabaseHelper db) {
        String uid = getFirebaseUid(context);
        return uid == null ? null : db.getTutorByUid(uid);
    }
}
