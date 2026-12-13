package com.example.drynks.network;

import com.example.drynks.model.*;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.*;

public interface InteractionsApi {
    @GET("drinks/{drinkId}/comments")
    Call<List<CommentResponse>> getComments(@Path("drinkId") long drinkId);

    @POST("drinks/{drinkId}/comments")
    Call<CommentResponse> addComment(@Path("drinkId") long drinkId, @Body CommentRequest request);

    @PUT("drinks/{drinkId}/rating")
    Call<Void> rate(@Path("drinkId") long drinkId, @Body RatingRequest request);

    @GET("lists")
    Call<List<FavoriteListResponse>> getLists();

    @POST("lists")
    Call<FavoriteListResponse> createList(@Body FavoriteListRequest request);

    @POST("lists/{listId}/items")
    Call<Void> addFavorite(@Path("listId") long listId, @Body AddItemRequest request);

    @DELETE("lists/{listId}/items/{drinkId}")
    Call<Void> removeFavorite(@Path("listId") long listId, @Path("drinkId") long drinkId);

    @GET("shares/inbox")
    Call<List<ShareResponse>> getInbox();

    @GET("stats")
    Call<List<DrinkStatsResponse>> getStats(@Query("drinkIds") String drinkIds);
}
