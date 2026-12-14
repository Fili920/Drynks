package com.example.drynks.drinks.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.ShareApi;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.api.UsersApi;
import com.example.drynks.drinks.model.ShareRequest;
import com.example.drynks.drinks.model.UserPage;
import com.example.drynks.drinks.model.UserSummary;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ShareViewModel extends AndroidViewModel {
    private final UsersApi users;
    private final ShareApi shares;

    public final MutableLiveData<List<UserSummary>> following = new MutableLiveData<>();
    public final MutableLiveData<String> message = new MutableLiveData<>();

    public ShareViewModel(@NonNull Application app) {
        super(app);
        users = ApiClient.users(app);
        shares = ApiClient.shares(app);
    }

    /** Who can I share with? The people I follow. */
    public void loadFollowing() {
        long me = new TokenStore(getApplication()).userId();
        if (me < 0) { message.setValue("Inicia sessão para partilhar."); return; }

        users.following(me, 100).enqueue(new Callback<UserPage>() {
            @Override public void onResponse(Call<UserPage> c, Response<UserPage> r) {
                if (r.isSuccessful() && r.body() != null && r.body().content != null)
                    following.setValue(r.body().content);
                else message.setValue(r.code() == 401
                        ? "A sessão expirou. Inicia sessão outra vez."
                        : "Não foi possível obter quem segues (" + r.code() + ").");
            }
            @Override public void onFailure(Call<UserPage> c, Throwable t) {
                message.setValue("Sem ligação ao servidor.");
            }
        });
    }

    public void share(UserSummary to, long drinkId, String text) {
        String msg = (text == null || text.isEmpty()) ? null : text;
        shares.share(new ShareRequest(to.id, drinkId, msg)).enqueue(new Callback<Void>() {
            @Override public void onResponse(Call<Void> c, Response<Void> r) {
                message.setValue(r.isSuccessful()
                        ? "Partilhado com @" + to.username
                        : messageFor(r.code()));
            }
            @Override public void onFailure(Call<Void> c, Throwable t) {
                message.setValue("Sem ligação ao servidor.");
            }
        });
    }

    private String messageFor(int code) {
        switch (code) {
            case 401: return "Inicia sessão para partilhar.";
            case 400: return "Pedido inválido (mensagem com mais de 300 caracteres?).";
            default:  return "Erro do servidor (" + code + ").";
        }
    }
}