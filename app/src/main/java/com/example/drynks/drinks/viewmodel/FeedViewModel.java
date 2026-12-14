package com.example.drynks.drinks.viewmodel;

import android.app.Application;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.DrinksApi;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.api.UsersApi;
import com.example.drynks.drinks.model.DrinkSummary;
import com.example.drynks.drinks.model.UserPage;
import com.example.drynks.drinks.model.UserSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FeedViewModel extends AndroidViewModel {
    private static final int PAGE_SIZE = 20;        // same as the backend default
    private static final int MAX_FOLLOWING = 100;

    private final DrinksApi api;
    private final UsersApi users;
    private final List<DrinkSummary> items = new ArrayList<>();

    public final MutableLiveData<List<DrinkSummary>> feed = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    private String category, search, sort = "date";
    private boolean followingOnly = false;
    private String followingIds;                    // "2,7,9", reused by loadMore()
    private int page = 0, generation = 0;
    private boolean hasMore = true;
    private Call<?> current;                        // either request type

    private long loadedFor;

    public FeedViewModel(@NonNull Application app) {
        super(app);
        api = ApiClient.drinks(app);
        users = ApiClient.users(app);
        loadedFor = new TokenStore(app).userId();
        refresh();
    }

    public void refreshIfUserChanged(long current) {
        if (current != loadedFor) { loadedFor = current; refresh(); }
    }

    public String getCategory()     { return category; }
    public String getSearch()       { return search; }
    public String getSort()         { return sort; }
    public boolean isFollowingOnly(){ return followingOnly; }

    /** One call for every chip, so switching chips triggers a single reload. */
    public void setFilter(String cat, boolean following) {
        if (following) cat = null;
        if (Objects.equals(category, cat) && followingOnly == following) return;
        boolean modeChanged = followingOnly != following;
        category = cat;
        followingOnly = following;
        followingIds = null;
        if (modeChanged) {                          // never show "all drinks" under the "Seguidos" chip
            items.clear();
            feed.setValue(new ArrayList<>());
        }
        refresh();
    }

    public void setSort(String s) { if (!Objects.equals(sort, s)) { sort = s; refresh(); } }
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

        if (!followingOnly) { fetchDrinks(gen, reset, target, null); return; }

        // next pages reuse the list we already know
        if (!reset && followingIds != null) { fetchDrinks(gen, reset, target, followingIds); return; }

        long me = new TokenStore(getApplication()).userId();
        if (me < 0) {                               // visitor
            showNothing();
            error.setValue("Inicia sessão para ver quem segues.");
            return;
        }

        // step 1: whom do I follow? (users-service)
        Call<UserPage> call = users.following(me, MAX_FOLLOWING);
        current = call;
        call.enqueue(new Callback<UserPage>() {
            @Override public void onResponse(Call<UserPage> c, Response<UserPage> r) {
                if (gen != generation) return;
                if (!r.isSuccessful() || r.body() == null || r.body().content == null) {
                    loading.setValue(false);
                    error.setValue(r.code() == 401 ? "A sessão expirou. Inicia sessão outra vez."
                            : "Não foi possível obter quem segues (" + r.code() + ").");
                    return;
                }
                List<Long> ids = new ArrayList<>();
                for (UserSummary u : r.body().content) ids.add(u.id);
                if (ids.isEmpty()) { showNothing(); return; }   // follows nobody: skip the 2nd request
                followingIds = TextUtils.join(",", ids);
                // step 2: their drinks (drinks-service)
                fetchDrinks(gen, reset, target, followingIds);
            }
            @Override public void onFailure(Call<UserPage> c, Throwable t) {
                if (c.isCanceled() || gen != generation) return;
                loading.setValue(false);
                error.setValue("Sem ligação ao servidor.");
            }
        });
    }

    private void fetchDrinks(int gen, boolean reset, int target, String authorIds) {
        Call<List<DrinkSummary>> call = followingOnly
                ? api.followingFeed(authorIds, search, sort, target)
                : api.list(category, search, sort, target);
        current = call;
        call.enqueue(new Callback<List<DrinkSummary>>() {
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

    private void showNothing() {
        loading.setValue(false);
        items.clear();
        hasMore = false;
        feed.setValue(new ArrayList<>());
    }
}