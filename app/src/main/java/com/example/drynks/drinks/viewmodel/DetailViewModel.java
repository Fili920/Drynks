package com.example.drynks.drinks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.DrinksApi;
import com.example.drynks.drinks.model.DrinkDetail;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetailViewModel extends AndroidViewModel {
    private final DrinksApi api;
    public final MutableLiveData<DrinkDetail> detail = new MutableLiveData<>();
    public final MutableLiveData<String> error = new MutableLiveData<>();   // state, not an event
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    public DetailViewModel(@NonNull Application app) { super(app); api = ApiClient.drinks(app); }

    /** No-op if already loaded: GET /drinks/{id} increments viewCount, so rotating must not refetch. */
    public void load(long id) {
        if (detail.getValue() != null || Boolean.TRUE.equals(loading.getValue())) return;
        fetch(id,true);
    }
    public void retry(long id) { fetch(id,true); }

    public void refresh(long id) { fetch(id, false); }

    private void fetch(long id,boolean countView) {
        loading.setValue(true);
        error.setValue(null);
        api.detail(id,countView).enqueue(new Callback<DrinkDetail>() {
            @Override public void onResponse(Call<DrinkDetail> c, Response<DrinkDetail> r) {
                loading.setValue(false);
                if (r.isSuccessful() && r.body() != null) detail.setValue(r.body());
                else error.setValue(r.code() == 404
                        ? "Esta bebida não existe ou não está disponível para ti."
                        : "Erro do servidor (" + r.code() + ").");
            }
            @Override public void onFailure(Call<DrinkDetail> c, Throwable t) {
                loading.setValue(false);
                error.setValue("Sem ligação ao servidor.");
            }
        });
    }
}