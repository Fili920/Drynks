package com.example.drynks.network;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;

import java.time.Instant;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    public static final String INTERACTIONS_BASE_URL = "http://10.0.2.2:8083/";
    public static final String DRINKS_BASE_URL = "http://10.0.2.2:8082/";

    public static InteractionsApi interactions(Context context) {
        return retrofit(INTERACTIONS_BASE_URL, new AuthStore(context)).create(InteractionsApi.class);
    }

    public static DrinksApi drinks(Context context) {
        return retrofit(DRINKS_BASE_URL, new AuthStore(context)).create(DrinksApi.class);
    }

    private static Retrofit retrofit(String baseUrl, AuthStore authStore) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    String token = authStore.getToken();
                    if (token == null || token.isEmpty()) return chain.proceed(original);
                    Request authorized = original.newBuilder()
                            .header("Authorization", "Bearer " + token)
                            .build();
                    return chain.proceed(authorized);
                })
                .addInterceptor(logging)
                .build();

        Gson gson = new GsonBuilder()
                .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (json, type, context) ->
                        Instant.parse(json.getAsString()))
                .create();

        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();
    }
}
