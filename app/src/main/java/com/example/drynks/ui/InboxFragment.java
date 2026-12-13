package com.example.drynks.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drynks.R;
import com.example.drynks.model.ShareResponse;
import com.example.drynks.viewmodel.InteractionsViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class InboxFragment extends Fragment {
    private final InboxAdapter adapter = new InboxAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_inbox, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        InteractionsViewModel viewModel = new ViewModelProvider(requireActivity()).get(InteractionsViewModel.class);
        RecyclerView recyclerView = view.findViewById(R.id.inbox_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        viewModel.inbox.observe(getViewLifecycleOwner(), adapter::submit);
        viewModel.message.observe(getViewLifecycleOwner(), text ->
                Snackbar.make(view, text, Snackbar.LENGTH_SHORT).show());
        viewModel.loadInbox();
    }

    private static class InboxAdapter extends RecyclerView.Adapter<InboxAdapter.ViewHolder> {
        private final List<ShareResponse> items = new ArrayList<>();
        void submit(List<ShareResponse> inbox) {
            items.clear();
            if (inbox != null) items.addAll(inbox);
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
            holder.text.setText("De utilizador #" + share.fromUserId
                    + " · bebida #" + share.drinkId
                    + (share.message == null || share.message.isEmpty() ? "" : "\n" + share.message));
        }

        @Override public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView text;
            ViewHolder(TextView itemView) { super(itemView); text = itemView; }
        }
    }
}
