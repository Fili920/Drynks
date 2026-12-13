package com.example.drynks.drinks.api;

import com.example.drynks.drinks.model.UserSummary;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface UsersApi {
    @GET("users/{userId}/following")
    Call<List<UserSummary>> following(@Path("userId") long userId);
}
