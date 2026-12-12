package com.example.drynks.drinks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.DrinksApi;
import com.example.drynks.drinks.model.DrinkDetail;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DrinksViewModel extends AndroidViewModel {
    private final DrinksApi api;
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();
    public final MutableLiveData<DrinkDetail> published = new MutableLiveData<>();

    public DrinksViewModel(@NonNull Application app) {
        super(app);
        api = ApiClient.drinks(app);
    }

    private static RequestBody text(String s) {
        // charset matters: otherwise "hortelã" can arrive garbled
        return RequestBody.create(s, MediaType.parse("text/plain; charset=utf-8"));
    }

    public void publish(File photo, String title, String category, String ingredients,
                        String steps, boolean alcoholic, String description,
                        Double lat, Double lng) {
        loading.setValue(true);

        MultipartBody.Part photoPart = MultipartBody.Part.createFormData(
                "photo", photo.getName(),
                RequestBody.create(photo, MediaType.parse("image/jpeg")));

        Map<String, RequestBody> f = new HashMap<>();
        f.put("title", text(title));
        f.put("category", text(category));
        f.put("ingredients", text(ingredients));
        f.put("steps", text(steps));
        f.put("alcoholic", text(String.valueOf(alcoholic)));
        if (!description.isEmpty()) f.put("description", text(description));
        if (lat != null && lng != null) {          // GPS is optional
            f.put("latitude", text(String.valueOf(lat)));
            f.put("longitude", text(String.valueOf(lng)));
        }

        api.create(photoPart, f).enqueue(new Callback<DrinkDetail>() {
            @Override public void onResponse(Call<DrinkDetail> c, Response<DrinkDetail> r) {
                loading.setValue(false);
                if (r.isSuccessful()) published.setValue(r.body());
                else error.setValue(messageFor(r.code()));
            }
            @Override public void onFailure(Call<DrinkDetail> c, Throwable t) {
                loading.setValue(false);
                error.setValue("Sem ligação ao servidor. Tenta mais tarde.");
            }
        });
    }

    private String messageFor(int code) {
        switch (code) {
            case 401: return "Inicia sessão para publicar.";
            case 403: return "Menores não podem publicar bebidas com álcool.";
            case 413: return "A foto é demasiado grande (máx. 5 MB).";
            case 400: return "Dados inválidos. Verifica os campos e a foto.";
            default:  return "Erro do servidor (" + code + ").";
        }
    }
}