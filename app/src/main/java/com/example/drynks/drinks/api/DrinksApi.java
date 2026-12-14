package com.example.drynks.drinks.api;

import com.example.drynks.drinks.model.DrinkDetail;
import com.example.drynks.drinks.model.DrinkSummary;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.PartMap;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.Call;
import java.util.List;

public interface DrinksApi {
    @GET("drinks")
    Call<List<DrinkSummary>> list(@Query("category") String category,
                                  @Query("search") String search,
                                  @Query("sort") String sort,
                                  @Query("page") int page);

    @GET("drinks/{id}")
    Call<DrinkDetail> detail(@Path("id") long id, @Query("countView") boolean countView);

    @Multipart
    @POST("drinks")
    Call<DrinkDetail> create(@Part MultipartBody.Part photo,
                             @PartMap Map<String, RequestBody> fields);

    @GET("drinks")
    Call<List<DrinkSummary>> newFromAuthors(@Query("authorIds") String authorIds,
                                            @Query("since") String since,
                                            @Query("sort") String sort,
                                            @Query("size") int size);

    @GET("drinks")
    Call<List<DrinkSummary>> byAuthor(@Query("authorIds") long authorId,
                                      @Query("sort") String sort,
                                      @Query("page") int page);

    @GET("drinks")
    Call<List<DrinkSummary>> followingFeed(@Query("authorIds") String authorIds,
                                           @Query("search") String search,
                                           @Query("sort") String sort,
                                           @Query("page") int page);

}