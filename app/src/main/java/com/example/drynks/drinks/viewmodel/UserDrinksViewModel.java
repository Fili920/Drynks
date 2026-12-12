package com.example.drynks.drinks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.DrinksApi;
import com.example.drynks.drinks.model.DrinkSummary;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserDrinksViewModel extends AndroidViewModel {
    private static final int PAGE_SIZE = 20;

    private final DrinksApi api;
    private final List<DrinkSummary> items = new ArrayList<>();

    public final MutableLiveData<List<DrinkSummary>> drinks = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> failed = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    private long userId = -1;
    private int page = 0, generation = 0;
    private boolean hasMore = true;
    private Call<List<DrinkSummary>> current;

    public UserDrinksViewModel(@NonNull Application app) {
        super(app);
        api = ApiClient.drinks(app);
    }

    /** Safe to call on every onViewCreated: only the first call for a given user loads. */
    public void init(long id) {
        if (id == userId) return;
        userId = id;
        load(true);
    }

    public void refresh() { if (userId >= 0) load(true); }

    public void loadMore() {
        if (userId >= 0 && hasMore && !Boolean.TRUE.equals(loading.getValue())) load(false);
    }

    private void load(boolean reset) {
        if (current != null) current.cancel();
        final int gen = ++generation;
        final int target = reset ? 0 : page + 1;
        loading.setValue(true);
        failed.setValue(false);

        current = api.byAuthor(userId, "date", target);
        current.enqueue(new Callback<List<DrinkSummary>>() {
            @Override public void onResponse(Call<List<DrinkSummary>> c, Response<List<DrinkSummary>> r) {
                if (gen != generation) return;
                loading.setValue(false);
                if (!r.isSuccessful() || r.body() == null) {
                    fail("Erro do servidor (" + r.code() + ").");
                    return;
                }
                if (reset) items.clear();
                items.addAll(r.body());
                page = target;
                hasMore = r.body().size() == PAGE_SIZE;
                drinks.setValue(new ArrayList<>(items));
            }
            @Override public void onFailure(Call<List<DrinkSummary>> c, Throwable t) {
                if (c.isCanceled() || gen != generation) return;
                loading.setValue(false);
                fail("Sem ligação ao servidor.");
            }
        });
    }

    private void fail(String msg) {
        failed.setValue(true);
        if (!items.isEmpty()) error.setValue(msg);   // an empty list shows the retry state instead of a toast
    }

    @Override protected void onCleared() { if (current != null) current.cancel(); }
}