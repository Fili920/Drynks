package com.example.drynks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.model.*;
import com.example.drynks.repository.InteractionsRepository;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InteractionsViewModel extends AndroidViewModel {
    private final InteractionsRepository repository;

    public final MutableLiveData<DrinkDetail> drink = new MutableLiveData<>();
    public final MutableLiveData<List<CommentResponse>> comments = new MutableLiveData<>();
    public final MutableLiveData<List<FavoriteListResponse>> lists = new MutableLiveData<>();
    public final MutableLiveData<List<ShareResponse>> inbox = new MutableLiveData<>();
    public final MutableLiveData<List<DrinkStatsResponse>> stats = new MutableLiveData<>();
    public final MutableLiveData<String> message = new MutableLiveData<>();

    public InteractionsViewModel(@NonNull Application application) {
        super(application);
        repository = new InteractionsRepository(application);
    }

    public void loadDetail(long drinkId) {
        repository.drink(drinkId).enqueue(new Callback<DrinkDetail>() {
            @Override public void onResponse(@NonNull Call<DrinkDetail> call, @NonNull Response<DrinkDetail> response) {
                if (response.isSuccessful()) drink.setValue(response.body());
                else message.setValue("Não foi possível carregar a bebida (" + response.code() + ")");
            }
            @Override public void onFailure(@NonNull Call<DrinkDetail> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
        loadComments(drinkId);
    }

    public void loadComments(long drinkId) {
        repository.comments(drinkId).enqueue(new Callback<List<CommentResponse>>() {
            @Override public void onResponse(@NonNull Call<List<CommentResponse>> call, @NonNull Response<List<CommentResponse>> response) {
                if (response.isSuccessful()) comments.setValue(response.body());
                else message.setValue("Não foi possível carregar comentários");
            }
            @Override public void onFailure(@NonNull Call<List<CommentResponse>> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void addComment(long drinkId, String text) {
        repository.addComment(drinkId, text).enqueue(new Callback<CommentResponse>() {
            @Override public void onResponse(@NonNull Call<CommentResponse> call, @NonNull Response<CommentResponse> response) {
                if (response.isSuccessful()) {
                    message.setValue("Comentário publicado");
                    loadComments(drinkId);
                } else message.setValue("Autenticação necessária para comentar");
            }
            @Override public void onFailure(@NonNull Call<CommentResponse> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void rate(long drinkId, int stars) {
        repository.rate(drinkId, stars).enqueue(new Callback<Void>() {
            @Override public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) message.setValue("Avaliação guardada");
                else message.setValue("Autenticação necessária para avaliar");
            }
            @Override public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void loadLists() {
        repository.lists().enqueue(new Callback<List<FavoriteListResponse>>() {
            @Override public void onResponse(@NonNull Call<List<FavoriteListResponse>> call, @NonNull Response<List<FavoriteListResponse>> response) {
                if (response.isSuccessful()) lists.setValue(response.body());
                else message.setValue("Autenticação necessária para ver favoritos");
            }
            @Override public void onFailure(@NonNull Call<List<FavoriteListResponse>> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void createList(String name) {
        repository.createList(name).enqueue(new Callback<FavoriteListResponse>() {
            @Override public void onResponse(@NonNull Call<FavoriteListResponse> call, @NonNull Response<FavoriteListResponse> response) {
                if (response.isSuccessful()) {
                    message.setValue("Lista criada");
                    loadLists();
                } else message.setValue("Não foi possível criar a lista");
            }
            @Override public void onFailure(@NonNull Call<FavoriteListResponse> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void addFavorite(long listId, long drinkId) {
        repository.addFavorite(listId, drinkId).enqueue(new Callback<Void>() {
            @Override public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    message.setValue("Bebida adicionada aos favoritos");
                    loadLists();
                } else message.setValue("Não foi possível adicionar a bebida");
            }
            @Override public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void removeFavorite(long listId, long drinkId) {
        repository.removeFavorite(listId, drinkId).enqueue(new Callback<Void>() {
            @Override public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    message.setValue("Bebida removida dos favoritos");
                    loadLists();
                } else message.setValue("Não foi possível remover a bebida");
            }
            @Override public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void loadInbox() {
        repository.inbox().enqueue(new Callback<List<ShareResponse>>() {
            @Override public void onResponse(@NonNull Call<List<ShareResponse>> call, @NonNull Response<List<ShareResponse>> response) {
                if (response.isSuccessful()) inbox.setValue(response.body());
                else message.setValue("Autenticação necessária para ver partilhas");
            }
            @Override public void onFailure(@NonNull Call<List<ShareResponse>> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }

    public void loadStats(String drinkIds) {
        repository.stats(drinkIds).enqueue(new Callback<List<DrinkStatsResponse>>() {
            @Override public void onResponse(@NonNull Call<List<DrinkStatsResponse>> call, @NonNull Response<List<DrinkStatsResponse>> response) {
                if (response.isSuccessful()) stats.setValue(response.body());
                else message.setValue("Não foi possível carregar estatísticas");
            }
            @Override public void onFailure(@NonNull Call<List<DrinkStatsResponse>> call, @NonNull Throwable t) {
                message.setValue("Erro de rede: " + t.getMessage());
            }
        });
    }
}
