package com.example.drynks.drinks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.DrinksApi;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.model.DrinkSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FeedViewModel extends AndroidViewModel {
    private static final int PAGE_SIZE = 20;   // same as the backend default

    private final DrinksApi api;
    private final List<DrinkSummary> items = new ArrayList<>();

    public final MutableLiveData<List<DrinkSummary>> feed = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    private String category, search, sort = "date";
    private int page = 0, generation = 0;
    private boolean hasMore = true;
    private Call<List<DrinkSummary>> current;

    private long loadedFor;
    public FeedViewModel(@NonNull Application app) {
        super(app);
        api = ApiClient.drinks(app);
        loadedFor = new TokenStore(app).userId();
        refresh();
    }
    public void refreshIfUserChanged(long current) {
        if (current != loadedFor) { loadedFor = current; refresh(); }
    }

    public String getCategory() { return category; }
    public String getSearch()   { return search; }
    public String getSort()     { return sort; }

    public void setCategory(String c) { if (!Objects.equals(category, c)) { category = c; refresh(); } }
    public void setSort(String s)     { if (!Objects.equals(sort, s))     { sort = s;     refresh(); } }
    public void setSearch(String s) {
        if (s != null && s.trim().isEmpty()) s = null;
        else if (s != null) s = s.trim();
        if (!Objects.equals(search, s)) { search = s; refresh(); }
    }

    public void refresh()  { load(true); }
    public void loadMore() {
        if (hasMore && !Boolean.TRUE.equals(loading.getValue())) load(false);
    }

    private void load(boolean reset) {
        if (current != null) current.cancel();
        final int gen = ++generation;
        final int target = reset ? 0 : page + 1;
        loading.setValue(true);

        current = api.list(category, search, sort, target);
        current.enqueue(new Callback<List<DrinkSummary>>() {
            @Override public void onResponse(Call<List<DrinkSummary>> c, Response<List<DrinkSummary>> r) {
                if (gen != generation) return;            // a newer request replaced this one
                loading.setValue(false);
                if (!r.isSuccessful() || r.body() == null) {
                    error.setValue("Erro do servidor (" + r.code() + ").");
                    return;
                }
                if (reset) items.clear();
                items.addAll(r.body());
                page = target;
                hasMore = r.body().size() == PAGE_SIZE;
                feed.setValue(new ArrayList<>(items));    // new list instance, needed by DiffUtil
            }
            @Override public void onFailure(Call<List<DrinkSummary>> c, Throwable t) {
                if (c.isCanceled() || gen != generation) return;
                loading.setValue(false);
                error.setValue("Sem ligação ao servidor.");
            }
        });
    }
}