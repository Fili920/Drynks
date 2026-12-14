package com.example.drynks.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.R;
import com.example.drynks.drinks.viewmodel.InboxLookupViewModel;
import com.example.drynks.model.ShareResponse;
import com.example.drynks.viewmodel.InteractionsViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

public class InboxFragment extends Fragment {
    private final InboxAdapter adapter = new InboxAdapter(id -> openDrink(id));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_inbox, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        InteractionsViewModel viewModel = new ViewModelProvider(requireActivity()).get(InteractionsViewModel.class);
        InboxLookupViewModel lookup = new ViewModelProvider(this).get(InboxLookupViewModel.class);

        RecyclerView recyclerView = view.findViewById(R.id.inbox_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        viewModel.inbox.observe(getViewLifecycleOwner(), list -> {
            adapter.submit(list);
            lookup.resolve(list);
        });
        lookup.usernames.observe(getViewLifecycleOwner(), adapter::setUsernames);
        lookup.titles.observe(getViewLifecycleOwner(), adapter::setTitles);

        viewModel.message.observe(getViewLifecycleOwner(), text ->
                Snackbar.make(view, text, Snackbar.LENGTH_SHORT).show());
        viewModel.loadInbox();
    }

    private void openDrink(long drinkId) {
        Bundle args = new Bundle();
        args.putLong("drinkId", drinkId);
        NavHostFragment.findNavController(this).navigate(R.id.action_global_Detail, args);
    }

    private static class InboxAdapter extends RecyclerView.Adapter<InboxAdapter.ViewHolder> {
        private final List<ShareResponse> items = new ArrayList<>();
        private Map<Long, String> usernames = new HashMap<>();
        private Map<Long, String> titles = new HashMap<>();
        private final LongConsumer onOpen;

        InboxAdapter(LongConsumer onOpen) { this.onOpen = onOpen; }

        void submit(List<ShareResponse> inbox) {
            items.clear();
            if (inbox != null) items.addAll(inbox);
            notifyDataSetChanged();
        }
        void setUsernames(Map<Long, String> m) {
            usernames = m == null ? new HashMap<>() : m;
            notifyDataSetChanged();
        }
        void setTitles(Map<Long, String> m) {
            titles = m == null ? new HashMap<>() : m;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView text = new TextView(parent.getContext());
            text.setPadding(16, 24, 16, 24);
            return new ViewHolder(text);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ShareResponse share = items.get(position);
            String from = usernames.get(share.fromUserId);
            String title = titles.get(share.drinkId);

            // while a name is still loading (or failed), fall back to the ID
            String text = (from != null ? "@" + from : "Utilizador #" + share.fromUserId)
                    + " partilhou: " + (title != null ? title : "bebida #" + share.drinkId);
            if (share.message != null && !share.message.isEmpty()) text += "\n" + share.message;

            holder.text.setText(text);
            holder.text.setOnClickListener(v -> onOpen.accept(share.drinkId));
        }

        @Override public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView text;
            ViewHolder(TextView itemView) { super(itemView); text = itemView; }
        }
    }
}