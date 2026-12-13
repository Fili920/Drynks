package com.example.drynks.drinks.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.drynks.drinks.api.ApiClient;
import com.example.drynks.drinks.model.DrinkDetail;
import com.example.drynks.drinks.viewmodel.Categories;
import com.example.drynks.drinks.viewmodel.DetailViewModel;
import com.example.drynks.databinding.FragmentDetailBinding;

import java.util.Locale;

public class DetailFragment extends Fragment {
    private FragmentDetailBinding b;
    private DetailViewModel vm;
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

        b.btnRetry.setOnClickListener(x -> vm.retry(drinkId));

        vm.loading.observe(getViewLifecycleOwner(),
                on -> b.progress.setVisibility(on ? View.VISIBLE : View.GONE));
        vm.error.observe(getViewLifecycleOwner(), msg -> {
            b.errorBox.setVisibility(msg == null ? View.GONE : View.VISIBLE);
            if (msg != null) b.errorText.setText(msg);
        });
        vm.detail.observe(getViewLifecycleOwner(), d -> { if (d != null) show(d); });

        vm.load(drinkId);
    }

    private void show(DrinkDetail d) {
        b.content.setVisibility(View.VISIBLE);
        Glide.with(this).load(ApiClient.HOST + d.imageUrl).centerCrop().into(b.img);
        b.title.setText(d.title);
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
}