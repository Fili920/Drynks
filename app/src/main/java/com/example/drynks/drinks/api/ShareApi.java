package com.example.drynks.drinks.api;

import com.example.drynks.drinks.model.ShareRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ShareApi {
    @POST("shares")
    Call<Void> share(@Body ShareRequest body);   // we don't need the response body
}