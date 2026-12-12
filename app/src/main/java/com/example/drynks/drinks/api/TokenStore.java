package com.example.drynks.drinks.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public class TokenStore {
    private final SharedPreferences sp;
    public TokenStore(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("auth", Context.MODE_PRIVATE);
    }
    public void save(String token) { sp.edit().putString("token", token).apply(); }
    public String get()            { return sp.getString("token", null); }
    public void clear()            { sp.edit().remove("token").apply(); }

    public long userId() {
        String t = get();
        if (t == null) return -1;
        try {
            byte[] json = Base64.decode(t.split("\\.")[1], Base64.URL_SAFE);
            return new JSONObject(new String(json, StandardCharsets.UTF_8)).optLong("userId", -1);
        } catch (Exception e) {
            return -1;
        }
    }
}
