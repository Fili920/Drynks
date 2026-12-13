package com.example.drynks.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.R;
import com.example.drynks.model.CommentResponse;
import com.example.drynks.viewmodel.InteractionsViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class DetailFragment extends Fragment {
    private InteractionsViewModel viewModel;
    private final CommentsAdapter adapter = new CommentsAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(InteractionsViewModel.class);
        RecyclerView recyclerView = view.findViewById(R.id.comments_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        EditText drinkId = view.findViewById(R.id.drink_id);
        TextView title = view.findViewById(R.id.drink_title);
        TextView description = view.findViewById(R.id.drink_description);
        RatingBar ratingBar = view.findViewById(R.id.rating_bar);
        EditText commentText = view.findViewById(R.id.comment_text);

        view.findViewById(R.id.load_drink).setOnClickListener(v -> {
            try {
                viewModel.loadDetail(Long.parseLong(drinkId.getText().toString().trim()));
            } catch (NumberFormatException e) {
                Snackbar.make(view, "ID inválido", Snackbar.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.add_comment).setOnClickListener(v -> {
            String text = commentText.getText().toString().trim();
            if (text.isEmpty()) {
                Snackbar.make(view, "Escreve um comentário", Snackbar.LENGTH_SHORT).show();
                return;
            }
            try {
                viewModel.addComment(Long.parseLong(drinkId.getText().toString().trim()), text);
                commentText.setText("");
            } catch (NumberFormatException e) {
                Snackbar.make(view, "ID inválido", Snackbar.LENGTH_SHORT).show();
            }
        });

        ratingBar.setOnRatingBarChangeListener((ratingBarView, rating, fromUser) -> {
            if (!fromUser) return;
            try {
                viewModel.rate(Long.parseLong(drinkId.getText().toString().trim()), (int) rating);
            } catch (NumberFormatException e) {
                Snackbar.make(view, "ID inválido", Snackbar.LENGTH_SHORT).show();
            }
        });

        viewModel.drink.observe(getViewLifecycleOwner(), drink -> {
            title.setText(drink.title);
            description.setText(drink.description == null ? "" : drink.description);
        });
        viewModel.comments.observe(getViewLifecycleOwner(), adapter::submit);
        viewModel.message.observe(getViewLifecycleOwner(), text ->
                Snackbar.make(view, text, Snackbar.LENGTH_SHORT).show());
        viewModel.loadDetail(12);
    }

    private static class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.ViewHolder> {
        private final List<CommentResponse> items = new ArrayList<>();

        void submit(List<CommentResponse> comments) {
            items.clear();
            if (comments != null) items.addAll(comments);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView textView = new TextView(parent.getContext());
            textView.setPadding(12, 12, 12, 12);
            return new ViewHolder(textView);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CommentResponse comment = items.get(position);
            holder.text.setText(comment.username + ": " + comment.text);
        }

        @Override public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView text;
            ViewHolder(TextView itemView) {
                super(itemView);
                text = itemView;
            }
        }
    }
}
