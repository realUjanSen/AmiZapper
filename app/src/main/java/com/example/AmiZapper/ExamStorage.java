package com.example.amizapper;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public final class ExamStorage {
    private static final String PREFS_NAME = "ExamData";
    private static final String KEY_EXAMS = "exams";

    private ExamStorage() { }

    public static void save(Context context, List<ExamData> exams) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EXAMS, new Gson().toJson(exams))
                .apply();
    }

    public static List<ExamData> load(Context context) {
        String json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_EXAMS, null);
        if (json == null) return new ArrayList<>();
        Type type = new TypeToken<List<ExamData>>() { }.getType();
        List<ExamData> exams = new Gson().fromJson(json, type);
        return exams != null ? exams : new ArrayList<>();
    }

    /**
     * Combines freshly fetched exams with the stored ones so nothing disappears.
     * - If the server now says "Not announced" but we already had a room, keep the old room.
     * - Exams the server no longer lists are kept from the stored copy.
     */
    public static List<ExamData> merge(List<ExamData> stored, List<ExamData> fresh) {
        java.util.Map<String, ExamData> storedByKey = new java.util.LinkedHashMap<>();
        for (ExamData e : stored) storedByKey.put(key(e), e);

        List<ExamData> result = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ExamData f : fresh) {
            String k = key(f);
            seen.add(k);
            ExamData old = storedByKey.get(k);
            boolean freshHasRoom = f.getRoom() != null && !f.getRoom().equals("Not announced");
            if (!freshHasRoom && old != null && old.getRoom() != null && !old.getRoom().equals("Not announced")) {
                result.add(new ExamData(f.getCourseCode(), f.getCourseTitle(), f.getExamDate(), f.getExamTime(), old.getRoom()));
            } else {
                result.add(f);
            }
        }
        for (ExamData e : stored) {
            if (!seen.contains(key(e))) result.add(e);
        }
        return result;
    }

    private static String key(ExamData e) {
        return e.getCourseCode() + "|" + e.getExamDate() + "|" + e.getExamTime();
    }
}
