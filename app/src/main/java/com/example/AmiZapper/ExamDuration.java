package com.example.amizapper;

import android.content.Context;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Estimates how long an exam runs from the course's credit units. */
public class ExamDuration {
    private static final Pattern START = Pattern.compile("^(\\d{1,2}):(\\d{2})");

    /** 2 credits = 2 hours; 3 or 4 credits = 3 hours; anything else is unknown (-1). */
    public static int hoursFor(double credits) {
        if (credits == 2) return 2;
        if (credits == 3 || credits == 4) return 3;
        return -1;
    }

    /** "10:00" with a 3-hour estimate becomes "10:00 to 13:00". Unknown lengths show only the start time. */
    public static String timeRange(Context context, String examTime, String courseCode) {
        String start = examTime == null ? "" : examTime.trim();
        int hours = hoursFor(CreditStorage.get(context, courseCode));
        Matcher matcher = START.matcher(start);
        if (hours < 0 || !matcher.find()) {
            return start;
        }
        int minutes = Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2)) + hours * 60;
        return start + " to " + String.format(Locale.US, "%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }
}
