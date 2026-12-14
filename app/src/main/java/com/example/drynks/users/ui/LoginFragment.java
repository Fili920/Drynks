package com.example.drynks.users.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.drynks.R;
import com.example.drynks.databinding.FragmentLoginBinding;
import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.users.model.AuthResponse;
import com.example.drynks.users.model.LoginRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginFragment extends Fragment {
    private FragmentLoginBinding b;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentLoginBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        b.btnLogin.setOnClickListener(x -> submit());
        b.btnGoRegister.setOnClickListener(x ->
                NavHostFragment.findNavController(this).navigate(R.id.RegisterFragment));
    }

    private void submit() {
        String username = textOf(b.etUsername);
        String password = textOf(b.etPassword);
        if (username.isEmpty() || password.isEmpty()) {
            toast("Preenche utilizador e palavra-passe.");
            return;
        }

        setBusy(true);
        ApiClient.users(requireContext()).login(new LoginRequest(username, password))
                .enqueue(new Callback<AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthResponse> call,
                                           @NonNull Response<AuthResponse> response) {
                        if (b == null || !isAdded()) return;
                        setBusy(false);
                        if (!response.isSuccessful() || response.body() == null
                                || response.body().token == null) {
                            toast(response.code() == 401
                                    ? "Credenciais incorretas."
                                    : UserUiHelper.parseError(response, "Erro ao iniciar sessão"));
                            return;
                        }
                        new TokenStore(requireContext()).save(response.body().token);
                        toast("Sessão iniciada!");
                        NavController nav = NavHostFragment.findNavController(LoginFragment.this);
                        if (!nav.popBackStack()) nav.navigate(R.id.profileFragment);
                    }

                    @Override
                    public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                        if (b == null || !isAdded()) return;
                        setBusy(false);
                        toast("Sem ligação ao servidor.");
                    }
                });
    }

    private void setBusy(boolean busy) {
        b.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        b.btnLogin.setEnabled(!busy);
        b.btnGoRegister.setEnabled(!busy);
    }

    private static String textOf(android.widget.TextView tv) {
        CharSequence cs = tv.getText();
        return cs == null ? "" : cs.toString().trim();
    }

    private void toast(String msg) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
