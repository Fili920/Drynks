package com.example.drynks.drinks.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.drinks.model.DrinkSummary;
import com.example.drynks.drinks.viewmodel.Categories;
import com.example.drynks.drinks.api.ApiClient;

import java.util.Objects;
import java.util.Locale;

import com.example.drynks.databinding.ItemDrinkBinding;

import com.bumptech.glide.Glide;


public class DrinkAdapter extends ListAdapter<DrinkSummary, DrinkAdapter.VH> {

    public interface OnDrinkClick { void onClick(DrinkSummary d); }
    private final OnDrinkClick listener;

    private static final DiffUtil.ItemCallback<DrinkSummary> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull DrinkSummary a, @NonNull DrinkSummary b) {
            return a.id == b.id;
        }
        @Override public boolean areContentsTheSame(@NonNull DrinkSummary a, @NonNull DrinkSummary b) {
            return a.viewCount == b.viewCount && a.avgRating == b.avgRating
                    && a.ratingCount == b.ratingCount && Objects.equals(a.title, b.title);
        }
    };

    public DrinkAdapter(OnDrinkClick l) { super(DIFF); listener = l; }

    static class VH extends RecyclerView.ViewHolder {
        final ItemDrinkBinding b;
        VH(ItemDrinkBinding b) { super(b.getRoot()); this.b = b; }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int type) {
        return new VH(ItemDrinkBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        DrinkSummary d = getItem(pos);
        h.b.title.setText(d.title);
        h.b.author.setText("por @" + d.authorUsername);
        h.b.meta.setText(Categories.label(d.category) + (d.alcoholic ? " · +18" : ""));
        String rating = d.ratingCount == 0 ? "Sem avaliações"
                : String.format(Locale.getDefault(), "★ %.1f (%d)", d.avgRating, d.ratingCount);
        h.b.stats.setText(rating + " · " + d.viewCount + " visualizações");

        Glide.with(h.b.img).load(ApiClient.HOST + d.imageUrl)
                .centerCrop().placeholder(android.R.drawable.ic_menu_gallery).into(h.b.img);
        h.b.getRoot().setOnClickListener(v -> listener.onClick(d));
    }
}