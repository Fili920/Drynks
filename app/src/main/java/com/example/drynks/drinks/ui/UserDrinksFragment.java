package com.example.drynks.drinks.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.R;
import com.example.drynks.databinding.FragmentUserDrinksBinding;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.model.DrinkSummary;
import com.example.drynks.drinks.viewmodel.UserDrinksViewModel;

import java.util.List;

public class UserDrinksFragment extends Fragment {
    public static final String ARG_USER = "userId";

    public static UserDrinksFragment newInstance(long userId) {
        Bundle args = new Bundle();
        args.putLong(ARG_USER, userId);
        UserDrinksFragment f = new UserDrinksFragment();
        f.setArguments(args);
        return f;
    }

    private FragmentUserDrinksBinding b;
    private UserDrinksViewModel vm;
    private DrinkAdapter adapter;
    private boolean mine;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentUserDrinksBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        long userId = requireArguments().getLong(ARG_USER);
        mine = userId == new TokenStore(requireContext()).userId();

        vm = new ViewModelProvider(this).get(UserDrinksViewModel.class);

        adapter = new DrinkAdapter(d -> {
            Bundle args = new Bundle();
            args.putLong("drinkId", d.id);
            NavHostFragment.findNavController(this).navigate(R.id.action_global_Detail, args);
        });
        adapter.setStateRestorationPolicy(
                RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        b.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.list.setAdapter(adapter);
        b.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) return;
                LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
                if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 4)
                    vm.loadMore();
            }
        });

        vm.drinks.observe(getViewLifecycleOwner(), list -> { adapter.submitList(list); updateEmpty(); });
        vm.loading.observe(getViewLifecycleOwner(), on -> {
            b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
            updateEmpty();
        });
        vm.failed.observe(getViewLifecycleOwner(), f -> updateEmpty());
        vm.error.observe(getViewLifecycleOwner(), msg -> {
            if (msg == null) return;
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            vm.error.setValue(null);
        });

        vm.init(userId);   // after the observers exist
    }

    private void updateEmpty() {
        List<DrinkSummary> l = vm.drinks.getValue();
        boolean empty = l == null || l.isEmpty();
        boolean busy = Boolean.TRUE.equals(vm.loading.getValue());
        b.empty.setVisibility(empty && !busy ? View.VISIBLE : View.GONE);

        if (Boolean.TRUE.equals(vm.failed.getValue())) {
            b.empty.setText("Sem ligação ao servidor.\nToca para tentar novamente.");
            b.empty.setOnClickListener(x -> vm.refresh());
        } else {
            b.empty.setText(mine ? "Ainda não publicaste nenhuma bebida."
                    : "Este utilizador ainda não publicou bebidas.");
            b.empty.setOnClickListener(null);
            b.empty.setClickable(false);
        }
    }

    @Override public void onDestroyView() { super.onDestroyView(); b = null; }
}