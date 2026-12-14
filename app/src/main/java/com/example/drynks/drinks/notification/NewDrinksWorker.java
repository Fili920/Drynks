package com.example.drynks.drinks.notification;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.BackoffPolicy;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.model.DrinkSummary;
import com.example.drynks.drinks.model.UserSummary;
import com.example.drynks.users.model.UserPage;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

public class NewDrinksWorker extends Worker {

    public NewDrinksWorker(@NonNull Context ctx, @NonNull WorkerParameters p) { super(ctx, p); }

    public static void schedule(Context ctx) {
        Constraints c = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build();
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(
                NewDrinksWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(c)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "new-drinks", ExistingPeriodicWorkPolicy.KEEP, req);
    }

    @NonNull @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        long me = new TokenStore(ctx).userId();
        if (me < 0) return Result.success();                  // visitor: nobody to follow

        NotifyState state = new NotifyState(ctx);
        String since = state.lastSeen(me);
        if (since == null) {                                  // first run: set a baseline,
            state.setLastSeen(me, Instant.now().toString());  // don't flood with old drinks
            return Result.success();
        }

        try {
            // 1) whom do I follow? (users-service). Fall back to the last known list if it's down.
            String ids = state.following(me);
            try {
                List<Long> list = new ArrayList<>();
                boolean complete = false;
                for (int page = 0; !complete; page++) {
                    Response<UserPage> fr = ApiClient.users(ctx).following(me, page, 100).execute();
                    if (fr.code() == 401) return Result.success();   // token expired: wait for next login
                    if (!fr.isSuccessful() || fr.body() == null || fr.body().content == null) break;
                    for (UserSummary u : fr.body().content) list.add(u.id);
                    complete = fr.body().last;
                }
                if (complete) {
                    ids = TextUtils.join(",", list);
                    state.setFollowing(me, ids);
                }
            } catch (IOException ignored) { /* keep the cached list */ }

            if (ids == null) return Result.retry();           // never learned the list, can't reach server
            if (ids.isEmpty()) {                              // follows nobody
                state.setLastSeen(me, Instant.now().toString());
                return Result.success();
            }

            // 2) anything new from them? (drinks-service)
            Response<List<DrinkSummary>> dr =
                    ApiClient.drinks(ctx).newFromAuthors(ids, since, "date", 50).execute();
            if (!dr.isSuccessful() || dr.body() == null)
                return dr.code() >= 500 ? Result.retry() : Result.failure();

            List<DrinkSummary> fresh = dr.body();
            if (fresh.isEmpty()) return Result.success();

            state.setLastSeen(me, fresh.get(0).createdAt);    // newest first, using the server's own clock
            DrinkNotifier.show(ctx, fresh);
            return Result.success();

        } catch (IOException e) {
            return Result.retry();                            // drinks-service down: try later, nothing lost
        }
    }
}
