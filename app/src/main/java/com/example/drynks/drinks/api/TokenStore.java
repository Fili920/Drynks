package com.example.drynks.drinks.api;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStore {
    private final SharedPreferences sp;
    public TokenStore(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("auth", Context.MODE_PRIVATE);
    }
    public void save(String token) { sp.edit().putString("token", token).apply(); }
    public String get()            { return sp.getString("token", null); }
    public void clear()            { sp.edit().remove("token").apply(); }
}
