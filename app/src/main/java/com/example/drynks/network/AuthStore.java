package com.example.drynks.network;

import android.content.Context;
import android.content.SharedPreferences;

public class AuthStore {
    private final SharedPreferences preferences;

    public AuthStore(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences("drynks_auth", Context.MODE_PRIVATE);
    }

    public String getToken() {
        return preferences.getString("jwt", null);
    }

    public void setToken(String token) {
        preferences.edit().putString("jwt", token == null ? "" : token.trim()).apply();
    }
}
