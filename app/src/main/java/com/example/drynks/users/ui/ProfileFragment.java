package com.example.drynks.users.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.example.drynks.R;
import com.example.drynks.databinding.FragmentProfileBinding;
import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.users.model.UpdateProfileRequest;
import com.example.drynks.users.model.UserProfile;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {
    private FragmentProfileBinding b;
    private long argUserId = -1L;
    private boolean viewingOwnProfile;
    private UserProfile currentProfile;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<PickVisualMediaRequest> avatarPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) uploadSelectedAvatar(uri);
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentProfileBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        Bundle args = getArguments();
        argUserId = (args != null && args.containsKey("userId")) ? args.getLong("userId", -1L) : -1L;

        b.btnLogin.setOnClickListener(x -> navigate(R.id.LoginFragment, null));
        b.btnRegister.setOnClickListener(x -> navigate(R.id.RegisterFragment, null));
        b.btnSearchLoggedOut.setOnClickListener(x -> openSearch());
        b.btnSearchUsers.setOnClickListener(x -> openSearch());
        b.btnRetry.setOnClickListener(x -> load());

        b.btnChangeAvatar.setOnClickListener(x -> pickAvatar());
        b.avatar.setOnClickListener(x -> { if (viewingOwnProfile) pickAvatar(); });
        b.btnEditBio.setOnClickListener(x -> showEditBioDialog());
        b.btnFollow.setOnClickListener(x -> toggleFollow());
        b.btnLogout.setOnClickListener(x -> {
            new TokenStore(requireContext()).clear();
            currentProfile = null;
            load();
        });

        b.btnFollowers.setOnClickListener(x -> openUserList(R.id.followersFragment, "followers"));
        b.btnFollowing.setOnClickListener(x -> openUserList(R.id.followingFragment, "following"));
        b.btnUserDrinks.setOnClickListener(x -> {
            if (currentProfile == null) return;
            Bundle dArgs = new Bundle();
            dArgs.putLong("userId", currentProfile.id);
            navigate(R.id.UserDrinksFragment, dArgs);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        load();
    }

    private void load() {
        if (b == null) return;
        TokenStore tokens = new TokenStore(requireContext());
        long me = tokens.userId();
        boolean loggedIn = tokens.get() != null && me >= 0;

        viewingOwnProfile = (argUserId < 0) || (loggedIn && argUserId == me);
        if (viewingOwnProfile && !loggedIn) {
            showState(State.LOGGED_OUT, null);
            return;
        }

        showState(State.LOADING, null);
        Call<UserProfile> call = viewingOwnProfile
                ? ApiClient.users(requireContext()).me()
                : ApiClient.users(requireContext()).profile(argUserId);

        call.enqueue(new Callback<UserProfile>() {
            @Override
            public void onResponse(@NonNull Call<UserProfile> c,
                                   @NonNull Response<UserProfile> response) {
                if (b == null || !isAdded()) return;
                if (response.code() == 401 && viewingOwnProfile) {
                    new TokenStore(requireContext()).clear();
                    showState(State.LOGGED_OUT, null);
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    showState(State.ERROR, UserUiHelper.parseError(response, "Não foi possível carregar o perfil"));
                    return;
                }
                bindProfile(response.body());
            }

            @Override
            public void onFailure(@NonNull Call<UserProfile> c, @NonNull Throwable t) {
                if (b == null || !isAdded()) return;
                showState(State.ERROR, "Sem ligação ao servidor.");
            }
        });
    }

    private void bindProfile(UserProfile p) {
        currentProfile = p;
        showState(State.CONTENT, null);

        b.username.setText("@" + p.username);
        String desc = (p.description == null || p.description.trim().isEmpty())
                ? "Sem descrição."
                : p.description.trim();
        b.description.setText(desc);

        b.btnFollowers.setText(p.followersCount + (p.followersCount == 1 ? " seguidor" : " seguidores"));
        b.btnFollowing.setText(p.followingCount + " a seguir");

        String avatar = UserUiHelper.avatarUrl(p.profilePictureUrl);
        if (avatar != null) {
            Glide.with(this).load(avatar).circleCrop().placeholder(R.drawable.ic_profile).into(b.avatar);
        } else {
            b.avatar.setImageResource(R.drawable.ic_profile);
        }

        b.btnChangeAvatar.setVisibility(viewingOwnProfile ? View.VISIBLE : View.GONE);
        b.btnEditBio.setVisibility(viewingOwnProfile ? View.VISIBLE : View.GONE);
        b.btnSearchUsers.setVisibility(viewingOwnProfile ? View.VISIBLE : View.GONE);
        b.btnLogout.setVisibility(viewingOwnProfile ? View.VISIBLE : View.GONE);
        b.btnFollow.setVisibility(viewingOwnProfile ? View.GONE : View.VISIBLE);

        if (!viewingOwnProfile) {
            b.btnFollow.setText(p.isFollowing ? "A seguir" : "Seguir");
            b.btnFollow.setEnabled(true);
        }
    }

    private void toggleFollow() {
        if (currentProfile == null) return;
        if (new TokenStore(requireContext()).get() == null) {
            toast("Inicia sessão para seguir utilizadores.");
            return;
        }
        boolean wasFollowing = currentProfile.isFollowing;
        b.btnFollow.setEnabled(false);

        Call<Void> call = wasFollowing
                ? ApiClient.users(requireContext()).unfollow(currentProfile.id)
                : ApiClient.users(requireContext()).follow(currentProfile.id);

        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> response) {
                if (b == null || !isAdded()) return;
                b.btnFollow.setEnabled(true);
                if (!response.isSuccessful()) {
                    toast(UserUiHelper.parseError(response, "Não foi possível atualizar"));
                    return;
                }
                currentProfile.isFollowing = !wasFollowing;
                currentProfile.followersCount = Math.max(0,
                        currentProfile.followersCount + (wasFollowing ? -1 : 1));
                bindProfile(currentProfile);
            }

            @Override
            public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) {
                if (b == null || !isAdded()) return;
                b.btnFollow.setEnabled(true);
                toast("Sem ligação ao servidor.");
            }
        });
    }

    private void showEditBioDialog() {
        if (currentProfile == null) return;
        EditText input = new EditText(requireContext());
        input.setHint("Descrição");
        input.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(256) });
        if (currentProfile.description != null) input.setText(currentProfile.description);

        new AlertDialog.Builder(requireContext())
                .setTitle("Editar descrição")
                .setView(input)
                .setPositiveButton("Guardar", (d, w) -> updateDescription(input.getText().toString().trim()))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void updateDescription(String text) {
        b.progress.setVisibility(View.VISIBLE);
        ApiClient.users(requireContext()).updateMe(new UpdateProfileRequest(text))
                .enqueue(new Callback<UserProfile>() {
                    @Override
                    public void onResponse(@NonNull Call<UserProfile> c,
                                           @NonNull Response<UserProfile> response) {
                        if (b == null || !isAdded()) return;
                        b.progress.setVisibility(View.GONE);
                        if (!response.isSuccessful()) {
                            toast(UserUiHelper.parseError(response, "Erro ao guardar descrição"));
                            return;
                        }
                        if (currentProfile != null) {
                            currentProfile.description = text;
                            bindProfile(currentProfile);
                        }
                        toast("Perfil atualizado!");
                    }

                    @Override
                    public void onFailure(@NonNull Call<UserProfile> c, @NonNull Throwable t) {
                        if (b == null || !isAdded()) return;
                        b.progress.setVisibility(View.GONE);
                        toast("Sem ligação ao servidor.");
                    }
                });
    }

    private void pickAvatar() {
        avatarPicker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void uploadSelectedAvatar(Uri uri) {
        if (b == null) return;
        b.progress.setVisibility(View.VISIBLE);
        b.btnChangeAvatar.setEnabled(false);
        final Context app = requireContext().getApplicationContext();

        io.execute(() -> {
            File out = null;
            try {
                ImageDecoder.Source src = ImageDecoder.createSource(app.getContentResolver(), uri);
                Bitmap bmp = ImageDecoder.decodeBitmap(src, (decoder, info, s) -> {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                    float scale = Math.min(1f, 800f / Math.max(w, h));
                    if (scale < 1f) decoder.setTargetSize(Math.round(w * scale), Math.round(h * scale));
                });

                out = new File(app.getCacheDir(), "avatar_" + System.currentTimeMillis() + ".jpg");
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                }
                bmp.recycle();

                final File file = out;
                main.post(() -> sendAvatarFile(file));
            } catch (Exception e) {
                if (out != null) out.delete();
                main.post(() -> {
                    if (b == null || !isAdded()) return;
                    b.progress.setVisibility(View.GONE);
                    b.btnChangeAvatar.setEnabled(true);
                    toast("Não foi possível abrir a imagem.");
                });
            }
        });
    }

    private void sendAvatarFile(File file) {
        if (b == null || !isAdded()) {
            file.delete();
            return;
        }
        RequestBody body = RequestBody.create(file, MediaType.parse("image/jpeg"));
        MultipartBody.Part part = MultipartBody.Part.createFormData("file", file.getName(), body);

        ApiClient.users(requireContext()).updateAvatar(part).enqueue(new Callback<UserProfile>() {
            @Override
            public void onResponse(@NonNull Call<UserProfile> c,
                                   @NonNull Response<UserProfile> response) {
                file.delete();
                if (b == null || !isAdded()) return;
                b.progress.setVisibility(View.GONE);
                b.btnChangeAvatar.setEnabled(true);
                if (!response.isSuccessful() || response.body() == null) {
                    toast(UserUiHelper.parseError(response, "Erro ao atualizar foto"));
                    return;
                }
                if (currentProfile != null && response.body().profilePictureUrl != null) {
                    currentProfile.profilePictureUrl = response.body().profilePictureUrl;
                    bindProfile(currentProfile);
                } else {
                    load();
                }
                toast("Foto de perfil atualizada!");
            }

            @Override
            public void onFailure(@NonNull Call<UserProfile> c, @NonNull Throwable t) {
                file.delete();
                if (b == null || !isAdded()) return;
                b.progress.setVisibility(View.GONE);
                b.btnChangeAvatar.setEnabled(true);
                toast("Sem ligação ao servidor.");
            }
        });
    }

    private void openSearch() {
        Bundle args = new Bundle();
        args.putString("mode", "search");
        navigate(R.id.userSearchFragment, args);
    }

    private void openUserList(int destId, String mode) {
        if (currentProfile == null) return;
        Bundle args = new Bundle();
        args.putString("mode", mode);
        args.putLong("userId", currentProfile.id);
        navigate(destId, args);
    }

    private void navigate(int destId, Bundle args) {
        NavController nav = NavHostFragment.findNavController(this);
        nav.navigate(destId, args);
    }

    private enum State { LOADING, LOGGED_OUT, ERROR, CONTENT }

    private void showState(State state, String errorMessage) {
        b.progress.setVisibility(state == State.LOADING ? View.VISIBLE : View.GONE);
        b.loggedOutBox.setVisibility(state == State.LOGGED_OUT ? View.VISIBLE : View.GONE);
        b.errorBox.setVisibility(state == State.ERROR ? View.VISIBLE : View.GONE);
        b.content.setVisibility(state == State.CONTENT ? View.VISIBLE : View.GONE);
        if (errorMessage != null) b.errorText.setText(errorMessage);
    }

    private void toast(String msg) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }
}
