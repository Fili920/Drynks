package com.example.drynks.network;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.drynks.drinks.api.TokenStore;

public class AuthStore {
    private final TokenStore tokenStore;

    public AuthStore(Context context) {
        tokenStore = new TokenStore(context);
        SharedPreferences legacyPreferences = context.getApplicationContext()
                .getSharedPreferences("drynks_auth", Context.MODE_PRIVATE);
        String legacyToken = legacyPreferences.getString("jwt", null);
        if (tokenStore.get() == null && legacyToken != null && !legacyToken.trim().isEmpty()) {
            tokenStore.save(legacyToken.trim());
        }
        legacyPreferences.edit().remove("jwt").apply();
    }

    public String getToken() {
        return tokenStore.get();
    }

    public void setToken(String token) {
        String normalized = token == null ? "" : token.trim();
        if (normalized.isEmpty()) {
            tokenStore.clear();
        } else {
            tokenStore.save(normalized);
        }
    }
}
