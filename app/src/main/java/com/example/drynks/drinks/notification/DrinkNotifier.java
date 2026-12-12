package com.example.drynks.drinks.notification;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavDeepLinkBuilder;

import com.example.drynks.R;
import com.example.drynks.drinks.model.DrinkSummary;

import java.util.List;

public final class DrinkNotifier {
    public static final String CHANNEL_ID = "new_drinks";
    private static final int NOTIF_ID = 1;

    public static void createChannel(Context ctx) {
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Novas bebidas", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Avisos de novas bebidas de quem segues");
        ctx.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    @SuppressLint("MissingPermission")   // checked manually below
    public static void show(Context ctx, List<DrinkSummary> drinks) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;

        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)   // swap for your own icon later
                .setAutoCancel(true);

        if (drinks.size() == 1) {
            DrinkSummary d = drinks.get(0);
            Bundle args = new Bundle();
            args.putLong("drinkId", d.id);
            b.setContentTitle("Nova bebida de @" + d.authorUsername)
                    .setContentText(d.title)
                    .setContentIntent(open(ctx, R.id.DetailFragment, args));
        } else {
            String n = drinks.size() >= 50 ? "50+" : String.valueOf(drinks.size());
            NotificationCompat.InboxStyle inbox = new NotificationCompat.InboxStyle();
            for (int i = 0; i < Math.min(5, drinks.size()); i++)
                inbox.addLine("@" + drinks.get(i).authorUsername + ": " + drinks.get(i).title);
            b.setContentTitle(n + " novas bebidas de quem segues")
                    .setContentText("Toca para ver o feed")
                    .setStyle(inbox)
                    .setContentIntent(open(ctx, R.id.FeedFragment, null));
        }
        NotificationManagerCompat.from(ctx).notify(NOTIF_ID, b.build());
    }

    /** Opens the app straight on a screen, with Feed underneath so "back" still works. */
    private static PendingIntent open(Context ctx, int destination, Bundle args) {
        return new NavDeepLinkBuilder(ctx)
                .setGraph(R.navigation.nav_graph)
                .setDestination(destination, args)
                .createPendingIntent();
    }
}