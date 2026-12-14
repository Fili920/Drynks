package com.example.drynks.drinks.api;

import android.content.Context;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    public static final String HOST = "http://10.0.2.2:8082";        // drinks-service
    public static final String USERS_HOST = "http://10.0.2.2:8081";  // users-service
    private static OkHttpClient http;
    private static DrinksApi drinks;
    private static UsersApi users;

    public static final String INTERACTIONS_HOST = "http://10.0.2.2:8083";
    private static ShareApi shares;

    public static synchronized ShareApi shares(Context ctx) {
        if (shares == null) shares = retrofit(ctx, INTERACTIONS_HOST).create(ShareApi.class);
        return shares;
    }

    private static OkHttpClient http(Context ctx) {
        if (http == null) {
            TokenStore tokens = new TokenStore(ctx);
            HttpLoggingInterceptor log = new HttpLoggingInterceptor();
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);
            http = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request req = chain.request();
                        String t = tokens.get();
                        // /auth/** não leva token: um token antigo faria o servidor recusar o login
                        if (t != null && !req.url().encodedPath().startsWith("/auth/"))
                            req = req.newBuilder().header("Authorization", "Bearer " + t).build();
                        return chain.proceed(req);
                    })
                    .addInterceptor(log)
                    .build();
        }
        return http;
    }

    private static Retrofit retrofit(Context ctx, String host) {
        return new Retrofit.Builder().baseUrl(host + "/").client(http(ctx))
                .addConverterFactory(GsonConverterFactory.create()).build();
    }

    public static synchronized DrinksApi drinks(Context ctx) {
        if (drinks == null) drinks = retrofit(ctx, HOST).create(DrinksApi.class);
        return drinks;
    }

    public static synchronized UsersApi users(Context ctx) {
        if (users == null) users = retrofit(ctx, USERS_HOST).create(UsersApi.class);
        return users;
    }
}