package com.example.drynks.drinks.ui;

import android.os.Bundle;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.appcompat.widget.SearchView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.R;
import com.example.drynks.drinks.api.TokenStore;
import com.example.drynks.drinks.model.DrinkSummary;
import com.example.drynks.drinks.viewmodel.FeedViewModel;
import com.example.drynks.databinding.FragmentFeedBinding;

import java.util.Arrays;
import java.util.List;
import android.os.Handler;

public class FeedFragment extends Fragment {
    private static final String[] SORT_LABELS = {"Mais recentes", "Melhor avaliadas", "Mais vistas"};
    private static final String[] SORT_VALUES = {"date", "rating", "views"};

    private FragmentFeedBinding b;
    private FeedViewModel vm;
    private DrinkAdapter adapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String typed = "";
    private final Runnable applySearch = () -> vm.setSearch(typed);

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentFeedBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        vm = new ViewModelProvider(this).get(FeedViewModel.class);

        adapter = new DrinkAdapter(d -> {
            Bundle args = new Bundle();
            args.putLong("drinkId", d.id);
            NavHostFragment.findNavController(this).navigate(R.id.action_Feed_to_Detail, args);
        });
        // keeps the scroll position when coming back from the detail screen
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

        b.spSort.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, SORT_LABELS));
        restoreUi();   // BEFORE attaching listeners

        b.searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String q) { return true; }
            @Override public boolean onQueryTextChange(String q) {
                typed = q;
                handler.removeCallbacks(applySearch);
                handler.postDelayed(applySearch, 400);   // debounce
                return true;
            }
        });
        b.chipGroup.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            String tag = (String) group.findViewById(ids.get(0)).getTag();
            if ("FOLLOWING".equals(tag))  vm.setFilter(null, true);
            else if ("ALL".equals(tag))   vm.setFilter(null, false);
            else                          vm.setFilter(tag, false);
        });
        b.spSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View view, int pos, long id) {
                vm.setSort(SORT_VALUES[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        vm.feed.observe(getViewLifecycleOwner(), list -> { adapter.submitList(list); updateEmpty(); });
        vm.loading.observe(getViewLifecycleOwner(), on -> {
            b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
            updateEmpty();
        });
        vm.error.observe(getViewLifecycleOwner(), msg -> {
            if (msg == null) return;
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            vm.error.setValue(null);   // consume, so it doesn't reappear when the view is recreated
        });

        // PublishFragment sets this flag after a successful post
        NavBackStackEntry entry = NavHostFragment.findNavController(this).getCurrentBackStackEntry();
        if (entry != null) {
            entry.getSavedStateHandle().getLiveData("refresh", false)
                    .observe(getViewLifecycleOwner(), r -> {
                        if (r) { vm.refresh(); entry.getSavedStateHandle().set("refresh", false); }
                    });
        }
    }

    /** The ViewModel outlives the view, so after "back" the widgets must show its state again. */
    private void restoreUi() {
        b.searchView.setQuery(vm.getSearch() == null ? "" : vm.getSearch(), false);
        String cat = vm.isFollowingOnly() ? "FOLLOWING"
                : (vm.getCategory() == null ? "ALL" : vm.getCategory());
        for (int i = 0; i < b.chipGroup.getChildCount(); i++) {
            View chip = b.chipGroup.getChildAt(i);
            if (cat.equals(chip.getTag())) b.chipGroup.check(chip.getId());
        }
        b.spSort.setSelection(Arrays.asList(SORT_VALUES).indexOf(vm.getSort()));
    }

    private void updateEmpty() {
        List<DrinkSummary> l = vm.feed.getValue();
        boolean empty = l == null || l.isEmpty();
        b.empty.setText(vm.isFollowingOnly()
                ? "Ainda não segues ninguém,\nou ainda não publicaram bebidas."
                : "Sem bebidas para mostrar.");
        b.empty.setVisibility(empty && !Boolean.TRUE.equals(vm.loading.getValue())
                ? View.VISIBLE : View.GONE);
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(applySearch);
        b = null;
    }

    @Override public void onStart() {
        super.onStart();
        long me = new TokenStore(requireContext()).userId();
        boolean loggedIn = me >= 0;
        b.chipFollowing.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
        if (!loggedIn && vm.isFollowingOnly()) b.chipGroup.check(R.id.chipAll);  // fires the listener
        vm.refreshIfUserChanged(me);
    }
}