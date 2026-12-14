package com.example.drynks.drinks.api;


import com.example.drynks.drinks.model.UserPage;
import com.example.drynks.drinks.model.UserSummary;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface UsersApi {
    @GET("users/{userId}/following")
    Call<UserPage> following(@Path("userId") long userId, @Query("size") int size);

    @GET("users/{id}")
    Call<UserSummary> user(@Path("id") long id);
}
