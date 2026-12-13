package com.example.drynks.network;

import com.example.drynks.model.DrinkDetail;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface DrinksApi {
    @GET("drinks/{id}")
    Call<DrinkDetail> getDrink(@Path("id") long id);
}
