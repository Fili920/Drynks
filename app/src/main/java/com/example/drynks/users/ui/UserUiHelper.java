package com.example.drynks.users.ui;

import com.example.drynks.drinks.api.ApiClient;

import org.json.JSONObject;

import okhttp3.ResponseBody;
import retrofit2.Response;

final class UserUiHelper {
    private UserUiHelper() {}

    static String avatarUrl(String path) {
        if (path == null || path.trim().isEmpty()) return null;
        return path.startsWith("http") ? path : ApiClient.USERS_HOST + path;
    }

    static String parseError(Response<?> response, String fallback) {
        if (response == null) return fallback;
        try (ResponseBody err = response.errorBody()) {
            if (err == null) return fallback;
            String raw = err.string();
            if (raw == null || raw.trim().isEmpty()) return fallback;
            JSONObject obj = new JSONObject(raw);
            String msg = obj.optString("message", "");
            if (!msg.isEmpty()) return msg;
        } catch (Exception ignored) {
        }
        return fallback + " (" + response.code() + ")";
    }
}
