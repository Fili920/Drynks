package com.example.drynks.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.drynks.R;
import com.example.drynks.model.DrinkStatsResponse;
import com.example.drynks.viewmodel.InteractionsViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class DashboardFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        InteractionsViewModel viewModel = new ViewModelProvider(requireActivity()).get(InteractionsViewModel.class);
        EditText ids = view.findViewById(R.id.drink_ids);
        TextView output = view.findViewById(R.id.stats_output);

        view.findViewById(R.id.load_stats).setOnClickListener(v ->
                viewModel.loadStats(ids.getText().toString().trim()));

        viewModel.stats.observe(getViewLifecycleOwner(), stats -> {
            StringBuilder text = new StringBuilder();
            if (stats == null || stats.isEmpty()) {
                text.append("Sem dados.");
            } else {
                for (DrinkStatsResponse stat : stats) {
                    text.append("Bebida #").append(stat.drinkId)
                            .append("\nComentários: ").append(stat.commentCount)
                            .append("\nAvaliações: ").append(formatHistogram(stat))
                            .append("\n\n");
                }
            }
            output.setText(text.toString().trim());
        });
        viewModel.message.observe(getViewLifecycleOwner(), text ->
                Snackbar.make(view, text, Snackbar.LENGTH_SHORT).show());
        viewModel.loadStats("12");
    }

    private String formatHistogram(DrinkStatsResponse stat) {
        if (stat.ratingHistogram == null) return "sem dados";
        StringBuilder result = new StringBuilder();
        for (int stars = 1; stars <= 5; stars++) {
            Long count = stat.ratingHistogram.get(stars);
            result.append(stars).append("★=").append(count == null ? 0 : count).append(" ");
        }
        return result.toString();
    }
}
