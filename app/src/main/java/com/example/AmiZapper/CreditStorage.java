package com.example.amizapper;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;
import java.util.Map;

/** Keeps course credit units on the device so durations still work offline. */
public class CreditStorage {
    private static final String PREFS = "course_credits";

    public static void save(Context context, Map<String, Double> creditsByCode) {
        SharedPreferences.Editor editor = prefs(context).edit();
        for (Map.Entry<String, Double> entry : creditsByCode.entrySet()) {
            editor.putFloat(entry.getKey(), entry.getValue().floatValue());
        }
        editor.apply();
    }

    /** Returns the course's credit units, or -1 if they are not known. */
    public static double get(Context context, String courseCode) {
        String key = normalize(courseCode);
        SharedPreferences prefs = prefs(context);
        if (prefs.contains(key)) {
            return prefs.getFloat(key, -1f);
        }
        int fallback = SubjectMapper.getCredits(key);
        return fallback > 0 ? fallback : -1;
    }

    private static String normalize(String courseCode) {
        return courseCode == null ? "" : courseCode.replace(" ", "").toUpperCase(Locale.US);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
