package com.example.drynks.drinks;

import android.app.Application;

import com.example.drynks.drinks.notification.DrinkNotifier;
import com.example.drynks.drinks.notification.NewDrinksWorker;

public class DrynksApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        DrinkNotifier.createChannel(this);
        NewDrinksWorker.schedule(this);
    }
}