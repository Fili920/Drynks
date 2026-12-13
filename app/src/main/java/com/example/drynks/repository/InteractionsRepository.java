package com.example.drynks.repository;

import android.content.Context;

import com.example.drynks.model.*;
import com.example.drynks.network.DrinksApi;
import com.example.drynks.network.InteractionsApi;
import com.example.drynks.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;

public class InteractionsRepository {
    private final InteractionsApi interactions;
    private final DrinksApi drinks;

    public InteractionsRepository(Context context) {
        interactions = RetrofitClient.interactions(context);
        drinks = RetrofitClient.drinks(context);
    }

    public Call<List<CommentResponse>> comments(long drinkId) {
        return interactions.getComments(drinkId);
    }

    public Call<CommentResponse> addComment(long drinkId, String text) {
        return interactions.addComment(drinkId, new CommentRequest(text));
    }

    public Call<Void> rate(long drinkId, int stars) {
        return interactions.rate(drinkId, new RatingRequest(stars));
    }

    public Call<DrinkDetail> drink(long drinkId) {
        return drinks.getDrink(drinkId);
    }

    public Call<List<FavoriteListResponse>> lists() {
        return interactions.getLists();
    }

    public Call<FavoriteListResponse> createList(String name) {
        return interactions.createList(new FavoriteListRequest(name));
    }

    public Call<Void> addFavorite(long listId, long drinkId) {
        return interactions.addFavorite(listId, new AddItemRequest(drinkId));
    }

    public Call<Void> removeFavorite(long listId, long drinkId) {
        return interactions.removeFavorite(listId, drinkId);
    }

    public Call<List<ShareResponse>> inbox() {
        return interactions.getInbox();
    }

    public Call<List<DrinkStatsResponse>> stats(String drinkIds) {
        return interactions.getStats(drinkIds);
    }
}
