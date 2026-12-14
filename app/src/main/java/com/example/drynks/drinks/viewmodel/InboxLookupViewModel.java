package com.example.drynks.drinks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.DrinksApi;
import com.example.drynks.drinks.api.UsersApi;
import com.example.drynks.drinks.model.DrinkDetail;
import com.example.drynks.drinks.model.UserSummary;
import com.example.drynks.model.ShareResponse;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InboxLookupViewModel extends AndroidViewModel {
    private final UsersApi users;
    private final DrinksApi drinks;

    public final MutableLiveData<Map<Long, String>> usernames = new MutableLiveData<>(new HashMap<>());
    public final MutableLiveData<Map<Long, String>> titles = new MutableLiveData<>(new HashMap<>());

    // IDs already requested, so each one is fetched only once
    private final Set<Long> askedUsers = new HashSet<>();
    private final Set<Long> askedDrinks = new HashSet<>();

    public InboxLookupViewModel(@NonNull Application app) {
        super(app);
        users = ApiClient.users(app);
        drinks = ApiClient.drinks(app);
    }

    public void resolve(List<ShareResponse> shares) {
        if (shares == null) return;
        for (ShareResponse s : shares) {
            if (s.fromUserId != null && askedUsers.add(s.fromUserId)) fetchUser(s.fromUserId);
            if (s.drinkId != null && askedDrinks.add(s.drinkId)) fetchDrink(s.drinkId);
        }
    }

    private void fetchUser(long id) {
        users.user(id).enqueue(new Callback<UserSummary>() {
            @Override public void onResponse(Call<UserSummary> c, Response<UserSummary> r) {
                if (r.isSuccessful() && r.body() != null) put(usernames, id, r.body().username);
                else askedUsers.remove(id);              // allow a retry on the next load
            }
            @Override public void onFailure(Call<UserSummary> c, Throwable t) {
                askedUsers.remove(id);
            }
        });
    }

    private void fetchDrink(long id) {
        drinks.detail(id, false).enqueue(new Callback<DrinkDetail>() {   // false = don't count a view
            @Override public void onResponse(Call<DrinkDetail> c, Response<DrinkDetail> r) {
                if (r.isSuccessful() && r.body() != null) put(titles, id, r.body().title);
                else if (r.code() == 404) put(titles, id, "Bebida indisponível");   // deleted, or +18 and you're a minor
                else askedDrinks.remove(id);
            }
            @Override public void onFailure(Call<DrinkDetail> c, Throwable t) {
                askedDrinks.remove(id);
            }
        });
    }

    private static void put(MutableLiveData<Map<Long, String>> live, long key, String value) {
        Map<Long, String> copy = new HashMap<>(live.getValue());
        copy.put(key, value);
        live.setValue(copy);
    }
}