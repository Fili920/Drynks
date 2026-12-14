package com.example.drynks.users.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.drynks.R;
import com.example.drynks.databinding.FragmentUserListBinding;
import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.model.UserSummary;
import com.example.drynks.users.model.UserPage;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserListFragment extends Fragment {
    private static final int PAGE_SIZE = 20;

    private FragmentUserListBinding b;
    private final UserAdapter adapter = new UserAdapter();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String mode = "search";
    private long userId = -1L;
    private String searchTerm = "";
    private int page = 0;
    private boolean last = false;
    private boolean loading = false;
    private Call<?> activeCall;

    private final Runnable runSearch = () -> fetchSearch(searchTerm);

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentUserListBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        Bundle args = getArguments();
        if (args != null) {
            mode = args.getString("mode", "search");
            userId = args.getLong("userId", -1L);
        }

        b.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.list.setAdapter(adapter);

        if ("search".equals(mode)) {
            b.searchView.setVisibility(View.VISIBLE);
            b.searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String q) {
                    searchTerm = q == null ? "" : q.trim();
                    handler.removeCallbacks(runSearch);
                    fetchSearch(searchTerm);
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String q) {
                    searchTerm = q == null ? "" : q.trim();
                    handler.removeCallbacks(runSearch);
                    handler.postDelayed(runSearch, 350);
                    return true;
                }
            });
            updateEmpty();
        } else {
            b.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                    if (dy <= 0 || loading || last) return;
                    LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
                    if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 4) {
                        fetchPage();
                    }
                }
            });
            fetchPage();
        }
    }

    private void fetchSearch(String term) {
        if (b == null || !isAdded()) return;
        if (activeCall != null) activeCall.cancel();

        if (term.isEmpty()) {
            setBusy(false);
            adapter.submit(new ArrayList<>());
            updateEmpty();
            return;
        }

        setBusy(true);
        Call<List<UserSummary>> call = ApiClient.users(requireContext()).search(term);
        activeCall = call;
        call.enqueue(new Callback<List<UserSummary>>() {
            @Override
            public void onResponse(@NonNull Call<List<UserSummary>> c,
                                   @NonNull Response<List<UserSummary>> response) {
                if (b == null || !isAdded()) return;
                setBusy(false);
                if (!response.isSuccessful() || response.body() == null) {
                    toast(UserUiHelper.parseError(response, "Erro na pesquisa"));
                    return;
                }
                adapter.submit(response.body());
                updateEmpty();
            }

            @Override
            public void onFailure(@NonNull Call<List<UserSummary>> c, @NonNull Throwable t) {
                if (c.isCanceled() || b == null || !isAdded()) return;
                setBusy(false);
                toast("Sem ligação ao servidor.");
            }
        });
    }

    private void fetchPage() {
        if (b == null || !isAdded() || loading || last || userId < 0) return;
        setBusy(true);

        Call<UserPage> call = "followers".equals(mode)
                ? ApiClient.users(requireContext()).followers(userId, page, PAGE_SIZE)
                : ApiClient.users(requireContext()).following(userId, page, PAGE_SIZE);
        activeCall = call;

        call.enqueue(new Callback<UserPage>() {
            @Override
            public void onResponse(@NonNull Call<UserPage> c,
                                   @NonNull Response<UserPage> response) {
                if (b == null || !isAdded()) return;
                setBusy(false);
                if (!response.isSuccessful() || response.body() == null) {
                    toast(UserUiHelper.parseError(response, "Erro ao carregar utilizadores"));
                    return;
                }
                UserPage body = response.body();
                if (page == 0) adapter.submit(body.content);
                else adapter.append(body.content);
                last = body.last;
                page++;
                updateEmpty();
            }

            @Override
            public void onFailure(@NonNull Call<UserPage> c, @NonNull Throwable t) {
                if (c.isCanceled() || b == null || !isAdded()) return;
                setBusy(false);
                toast("Sem ligação ao servidor.");
                updateEmpty();
            }
        });
    }

    private void setBusy(boolean busy) {
        loading = busy;
        if (b != null) b.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void updateEmpty() {
        if (b == null) return;
        boolean isEmpty = adapter.getItemCount() == 0 && !loading;
        b.empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if ("search".equals(mode)) {
            b.empty.setText(searchTerm.isEmpty()
                    ? "Escreve um nome para pesquisar."
                    : "Nenhum utilizador encontrado.");
        } else if ("followers".equals(mode)) {
            b.empty.setText("Ainda sem seguidores.");
        } else {
            b.empty.setText("Ainda não segue ninguém.");
        }
    }

    private void toast(String msg) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(runSearch);
        if (activeCall != null) activeCall.cancel();
        b = null;
    }

    private class UserAdapter extends RecyclerView.Adapter<UserAdapter.VH> {
        private final List<UserSummary> items = new ArrayList<>();

        void submit(List<UserSummary> list) {
            items.clear();
            if (list != null) items.addAll(list);
            notifyDataSetChanged();
        }

        void append(List<UserSummary> list) {
            if (list == null || list.isEmpty()) return;
            int start = items.size();
            items.addAll(list);
            notifyItemRangeInserted(start, list.size());
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_user, parent, false);
            return new VH(row);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            UserSummary u = items.get(position);
            h.username.setText("@" + u.username);
            String avatar = UserUiHelper.avatarUrl(u.avatarUrl);
            if (avatar != null) {
                Glide.with(h.avatar).load(avatar).circleCrop()
                        .placeholder(R.drawable.ic_profile).into(h.avatar);
            } else {
                h.avatar.setImageResource(R.drawable.ic_profile);
            }
            h.itemView.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putLong("userId", u.id);
                NavHostFragment.findNavController(UserListFragment.this)
                        .navigate(R.id.userProfileFragment, args);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ImageView avatar;
            final TextView username;

            VH(@NonNull View itemView) {
                super(itemView);
                avatar = itemView.findViewById(R.id.avatar);
                username = itemView.findViewById(R.id.username);
            }
        }
    }
}
