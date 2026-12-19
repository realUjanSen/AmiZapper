package com.example.amizapper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Reads each course's credit units from the course-coding page.
 * Each course has a hidden NewCourseName input ("CODE - Title [ 3 ]") and a
 * hidden TotalCreditUnit input ("3.00") sharing the same index.
 */
public class CreditFetcher {
    private static final String COURSE_CODING_URL = "https://s.amizone.net/Electives/NewCourseCoding?Areas=Electives";
    private static final Pattern NAME_ID = Pattern.compile("CourseMasterList_(\\d+)__NewCourseName");
    private static final Pattern CODE = Pattern.compile("([A-Za-z]+\\s?\\d+[A-Za-z]?)\\s*-");

    private final CookieManager cookieManager;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .build();

    public interface FetchCallback {
        void onSuccess(Map<String, Double> creditsByCode);
        void onError(String error);
    }

    public CreditFetcher(CookieManager cookieManager) {
        this.cookieManager = cookieManager;
    }

    public void fetch(FetchCallback callback) {
        new Thread(() -> {
            try {
                String cookies = cookieManager.getCookieString();
                if (cookies == null || cookies.isEmpty()) {
                    callback.onError("No cookies");
                    return;
                }
                Request request = new Request.Builder()
                        .url(COURSE_CODING_URL)
                        .header("Cookie", cookies)
                        .header("User-Agent", "Mozilla/5.0 (Android) AppleWebKit/537.36 Chrome/121 Safari/537.36")
                        .header("Referer", "https://s.amizone.net/Home")
                        .build();
                try (Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful() || response.body() == null) {
                        callback.onError("Request failed: " + response.code());
                        return;
                    }
                    Map<String, Double> credits = parse(response.body().string());
                    if (credits.isEmpty()) {
                        callback.onError("No course credits found");
                    } else {
                        callback.onSuccess(credits);
                    }
                }
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    static Map<String, Double> parse(String html) {
        Map<String, Double> result = new HashMap<>();
        Document doc = Jsoup.parse(html);
        Elements nameInputs = doc.select("input[id$=__NewCourseName]");
        for (Element nameInput : nameInputs) {
            Matcher idMatcher = NAME_ID.matcher(nameInput.id());
            if (!idMatcher.find()) continue;

            Matcher codeMatcher = CODE.matcher(Jsoup.parse(nameInput.attr("value")).text());
            if (!codeMatcher.find()) continue;

            Element creditInput = doc.getElementById("CourseMasterList_" + idMatcher.group(1) + "__TotalCreditUnit");
            if (creditInput == null) continue;
            try {
                double credits = Double.parseDouble(creditInput.attr("value").trim());
                String code = codeMatcher.group(1).replace(" ", "").toUpperCase(Locale.US);
                result.put(code, credits);
            } catch (NumberFormatException ignored) {
                // Skip entries without a numeric credit value
            }
        }
        return result;
    }
}
