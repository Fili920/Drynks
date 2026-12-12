package com.example.drynks.drinks.api;

import android.content.Context;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    public static final String HOST = "http://10.0.2.2:8082";
    private static DrinksApi drinks;

    public static synchronized DrinksApi drinks(Context ctx) {
        if (drinks == null) {
            TokenStore tokens = new TokenStore(ctx);
            HttpLoggingInterceptor log = new HttpLoggingInterceptor();
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request req = chain.request();
                        String t = tokens.get();
                        if (t != null)
                            req = req.newBuilder().header("Authorization", "Bearer " + t).build();
                        return chain.proceed(req);
                    })
                    .addInterceptor(log)
                    .build();

            drinks = new Retrofit.Builder()
                    .baseUrl(HOST + "/")
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build().create(DrinksApi.class);
        }
        return drinks;
    }
}