package com.example.drynks.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.R;
import com.example.drynks.model.FavoriteListResponse;
import com.example.drynks.viewmodel.InteractionsViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class FavoritesFragment extends Fragment {
    private InteractionsViewModel viewModel;
    private final ListsAdapter adapter = new ListsAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_favorites, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(InteractionsViewModel.class);
        RecyclerView recyclerView = view.findViewById(R.id.lists);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        view.findViewById(R.id.create_list).setOnClickListener(v -> {
            EditText input = new EditText(requireContext());
            input.setHint("Nome da lista");
            new AlertDialog.Builder(requireContext())
                    .setTitle("Nova lista de favoritos")
                    .setView(input)
                    .setPositiveButton("Criar", (dialog, which) ->
                            viewModel.createList(input.getText().toString()))
                    .setNegativeButton("Cancelar", null)
                    .show();
        });

        viewModel.lists.observe(getViewLifecycleOwner(), adapter::submit);
        viewModel.message.observe(getViewLifecycleOwner(), text ->
                Snackbar.make(view, text, Snackbar.LENGTH_SHORT).show());
        viewModel.loadLists();
    }

    private static class ListsAdapter extends RecyclerView.Adapter<ListsAdapter.ViewHolder> {
        private final List<FavoriteListResponse> items = new ArrayList<>();
        void submit(List<FavoriteListResponse> lists) {
            items.clear();
            if (lists != null) items.addAll(lists);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView text = new TextView(parent.getContext());
            text.setTextSize(18);
            text.setPadding(16, 24, 16, 24);
            return new ViewHolder(text);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            FavoriteListResponse list = items.get(position);
            holder.text.setText(list.name + "  ·  #" + list.id);
        }

        @Override public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView text;
            ViewHolder(TextView itemView) { super(itemView); text = itemView; }
        }
    }
}
