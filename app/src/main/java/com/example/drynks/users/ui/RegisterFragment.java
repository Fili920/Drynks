package com.example.drynks.users.ui;

import android.app.DatePickerDialog;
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
import com.example.drynks.databinding.FragmentRegisterBinding;
import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.users.model.AuthResponse;
import com.example.drynks.users.model.LoginRequest;
import com.example.drynks.users.model.RegisterRequest;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterFragment extends Fragment {
    private FragmentRegisterBinding b;
    private int selYear = 2000;
    private int selMonth = 0;
    private int selDay = 1;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentRegisterBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        b.etBirthDate.setOnClickListener(x -> pickDate());
        b.btnRegister.setOnClickListener(x -> submit());
    }

    private void pickDate() {
        new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            selYear = year;
            selMonth = month;
            selDay = dayOfMonth;
            b.etBirthDate.setText(String.format(Locale.US, "%04d-%02d-%02d",
                    year, month + 1, dayOfMonth));
        }, selYear, selMonth, selDay).show();
    }

    private void submit() {
        String username = textOf(b.etUsername);
        String password = textOf(b.etPassword);
        String birthDate = textOf(b.etBirthDate);
        String description = textOf(b.etDescription);

        if (username.isEmpty() || password.isEmpty() || birthDate.isEmpty()) {
            toast("Preenche utilizador, palavra-passe e data de nascimento.");
            return;
        }

        setBusy(true);
        RegisterRequest req = new RegisterRequest(
                username, password, birthDate, description.isEmpty() ? null : description);
        ApiClient.users(requireContext()).register(req).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call,
                                   @NonNull Response<AuthResponse> response) {
                if (b == null || !isAdded()) return;
                if (!response.isSuccessful()) {
                    setBusy(false);
                    toast(UserUiHelper.parseError(response, "Erro ao criar conta"));
                    return;
                }
                autoLogin(username, password);
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                if (b == null || !isAdded()) return;
                setBusy(false);
                toast("Sem ligação ao servidor.");
            }
        });
    }

    private void autoLogin(String username, String password) {
        ApiClient.users(requireContext()).login(new LoginRequest(username, password))
                .enqueue(new Callback<AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthResponse> call,
                                           @NonNull Response<AuthResponse> response) {
                        if (b == null || !isAdded()) return;
                        setBusy(false);
                        NavController nav = NavHostFragment.findNavController(RegisterFragment.this);
                        if (response.isSuccessful() && response.body() != null
                                && response.body().token != null) {
                            new TokenStore(requireContext()).save(response.body().token);
                            toast("Conta criada com sucesso!");
                            nav.popBackStack(R.id.profileFragment, false);
                        } else {
                            toast("Conta criada! Inicia sessão.");
                            nav.popBackStack();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                        if (b == null || !isAdded()) return;
                        setBusy(false);
                        toast("Conta criada! Inicia sessão.");
                        NavHostFragment.findNavController(RegisterFragment.this).popBackStack();
                    }
                });
    }

    private void setBusy(boolean busy) {
        b.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        b.btnRegister.setEnabled(!busy);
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
