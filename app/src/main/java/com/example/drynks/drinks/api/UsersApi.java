package com.example.drynks.drinks.api;

import com.example.drynks.drinks.model.UserSummary;
import com.example.drynks.users.model.AuthResponse;
import com.example.drynks.users.model.LoginRequest;
import com.example.drynks.users.model.RegisterRequest;
import com.example.drynks.users.model.UpdateProfileRequest;
import com.example.drynks.users.model.UserPage;
import com.example.drynks.users.model.UserProfile;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface UsersApi {
    @POST("auth/register")
    Call<AuthResponse> register(@Body RegisterRequest body);

    @POST("auth/login")
    Call<AuthResponse> login(@Body LoginRequest body);

    @GET("users/me")
    Call<UserProfile> me();

    @GET("users/{userId}")
    Call<UserProfile> profile(@Path("userId") long userId);

    @GET("users/{id}")
    Call<UserSummary> user(@Path("id") long id);

    @PUT("users/me")
    Call<UserProfile> updateMe(@Body UpdateProfileRequest body);

    @Multipart
    @POST("users/me/avatar")
    Call<UserProfile> updateAvatar(@Part MultipartBody.Part file);

    @GET("users")
    Call<List<UserSummary>> search(@Query("search") String term);

    @POST("users/{userId}/follow")
    Call<Void> follow(@Path("userId") long userId);

    @DELETE("users/{userId}/follow")
    Call<Void> unfollow(@Path("userId") long userId);

    @GET("users/{userId}/followers")
    Call<UserPage> followers(@Path("userId") long userId,
                             @Query("page") int page, @Query("size") int size);

    @GET("users/{userId}/following")
    Call<com.example.drynks.drinks.model.UserPage> following(@Path("userId") long userId,
                                                             @Query("size") int size);

    @GET("users/{userId}/following")
    Call<UserPage> following(@Path("userId") long userId,
                             @Query("page") int page, @Query("size") int size);
}
