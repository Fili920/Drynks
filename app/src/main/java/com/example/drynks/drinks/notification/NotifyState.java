package com.example.drynks.drinks.notification;

import android.content.Context;
import android.content.SharedPreferences;

class NotifyState {
    private final SharedPreferences sp;
    NotifyState(Context c) { sp = c.getSharedPreferences("notify", Context.MODE_PRIVATE); }

    String lastSeen(long uid)              { return sp.getString("lastSeen_" + uid, null); }
    void setLastSeen(long uid, String s)   { sp.edit().putString("lastSeen_" + uid, s).apply(); }
    String following(long uid)             { return sp.getString("following_" + uid, null); }
    void setFollowing(long uid, String s)  { sp.edit().putString("following_" + uid, s).apply(); }
}