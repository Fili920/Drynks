package com.example.drynks.drinks.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.model.DrinkDetail;
import com.example.drynks.drinks.viewmodel.Categories;
import com.example.drynks.drinks.viewmodel.DetailViewModel;
import com.example.drynks.databinding.FragmentDetailBinding;
import com.example.drynks.model.CommentResponse;
import com.example.drynks.viewmodel.InteractionsViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DetailFragment extends Fragment {
    private FragmentDetailBinding b;
    private DetailViewModel vm;
    private InteractionsViewModel interactionsVm;
    private final CommentsAdapter commentsAdapter = new CommentsAdapter();
    private long drinkId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inf, ViewGroup c, Bundle s) {
        b = FragmentDetailBinding.inflate(inf, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, Bundle s) {
        super.onViewCreated(v, s);
        drinkId = requireArguments().getLong("drinkId");
        vm = new ViewModelProvider(this).get(DetailViewModel.class);
        interactionsVm = new ViewModelProvider(this).get(InteractionsViewModel.class);

        b.commentsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.commentsList.setAdapter(commentsAdapter);

        b.btnRetry.setOnClickListener(x -> vm.retry(drinkId));
        b.addComment.setOnClickListener(x -> {
            String text = b.commentText.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(requireContext(), "Escreve um comentário", Toast.LENGTH_SHORT).show();
                return;
            }
            interactionsVm.addComment(drinkId, text);
        });
        b.ratingBar.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
            if (fromUser && rating >= 1) interactionsVm.rate(drinkId, (int) rating);
        });

        vm.loading.observe(getViewLifecycleOwner(),
                on -> b.progress.setVisibility(on ? View.VISIBLE : View.GONE));
        vm.error.observe(getViewLifecycleOwner(), msg -> {
            b.errorBox.setVisibility(msg == null ? View.GONE : View.VISIBLE);
            if (msg != null) b.errorText.setText(msg);
        });
        vm.detail.observe(getViewLifecycleOwner(), d -> { if (d != null) show(d); });
        interactionsVm.comments.observe(getViewLifecycleOwner(), comments ->
                commentsAdapter.submit(comments));
        interactionsVm.message.observe(getViewLifecycleOwner(), message -> {
            if ("Avaliação guardada".equals(message)) vm.refresh(drinkId);
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            if ("Comentário publicado".equals(message)) b.commentText.setText("");
            interactionsVm.message.setValue(null);
        });

        vm.load(drinkId);
        interactionsVm.loadComments(drinkId);
    }

    private void show(DrinkDetail d) {
        b.content.setVisibility(View.VISIBLE);
        Glide.with(this).load(ApiClient.HOST + d.imageUrl).centerCrop().into(b.img);
        b.title.setText(d.title);
        b.meta.setOnClickListener(x -> {                       // abre o perfil do autor
            Bundle args = new Bundle();
            args.putLong("userId", d.authorId);
            NavHostFragment.findNavController(this).navigate(R.id.userProfileFragment, args);
        });
        b.meta.setText("por @" + d.authorUsername + " · " + Categories.label(d.category)
                + (d.alcoholic ? " · +18" : ""));
        String rating = d.ratingCount == 0 ? "Sem avaliações"
                : String.format(Locale.getDefault(), "★ %.1f (%d avaliações)", d.avgRating, d.ratingCount);
        b.stats.setText(rating + " · " + d.viewCount + " visualizações");

        boolean hasDesc = d.description != null && !d.description.isEmpty();
        b.description.setVisibility(hasDesc ? View.VISIBLE : View.GONE);
        if (hasDesc) b.description.setText(d.description);
        b.ingredients.setText(d.ingredients);
        b.steps.setText(d.steps);

        if (d.latitude != null && d.longitude != null) {
            b.btnMap.setVisibility(View.VISIBLE);
            b.btnMap.setOnClickListener(x -> openMap(d));
        }
    }

    private void openMap(DrinkDetail d) {
        Uri uri = Uri.parse(String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)",
                d.latitude, d.longitude, d.latitude, d.longitude, Uri.encode(d.title)));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), "Sem app de mapas instalada.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onDestroyView() { super.onDestroyView(); b = null; }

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
            TextView text = new TextView(parent.getContext());
            text.setPadding(12, 12, 12, 12);
            return new ViewHolder(text);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CommentResponse comment = items.get(position);
            holder.text.setText(comment.username + ": " + comment.text);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        private static class ViewHolder extends RecyclerView.ViewHolder {
            private final TextView text;

            private ViewHolder(TextView itemView) {
                super(itemView);
                text = itemView;
            }
        }
    }
}