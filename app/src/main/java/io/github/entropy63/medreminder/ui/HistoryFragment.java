package io.github.entropy63.medreminder.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import io.github.entropy63.medreminder.R;
import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.DoseLog;
import io.github.entropy63.medreminder.data.HistoryEntry;

/** Doses taken or skipped in the last 30 days, newest first. */
public class HistoryFragment extends Fragment {
    private static final long DAYS_30 = 30L * 24 * 60 * 60 * 1000;
    private final Adapter adapter = new Adapter();
    private TextView empty;
    private TextView summary;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list, container, false);
        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        empty = v.findViewById(R.id.empty);
        empty.setText(R.string.empty_history);
        summary = v.findViewById(R.id.summary);
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppDatabase.get(requireContext()).dao()
                .observeHistory(System.currentTimeMillis() - DAYS_30)
                .observe(getViewLifecycleOwner(), entries -> {
                    adapter.submit(entries);
                    empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
                    summary.setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);
                    int taken = 0;
                    for (HistoryEntry e : entries) if (DoseLog.TAKEN.equals(e.status)) taken++;
                    int pct = entries.isEmpty() ? 0 : Math.round(100f * taken / entries.size());
                    summary.setText(getString(R.string.history_summary, pct, taken, entries.size()));
                });
    }

    private static class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private List<HistoryEntry> items = new ArrayList<>();

        void submit(List<HistoryEntry> e) {
            items = e;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_history, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            HistoryEntry e = items.get(position);
            Context c = h.itemView.getContext();
            boolean taken = DoseLog.TAKEN.equals(e.status);
            String when = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(new Date(e.scheduledAt));
            String dose = e.unit == null || e.unit.isEmpty() ? e.dose : e.dose + " " + e.unit;
            String status = c.getString(taken ? R.string.status_taken : R.string.status_skipped);
            h.name.setText(e.name);
            h.detail.setText(c.getString(R.string.history_detail, dose, when));
            h.status.setText(status);
            h.status.setTextColor(ContextCompat.getColor(c,
                    taken ? R.color.status_taken : R.color.status_skipped));
            h.icon.setImageResource(taken ? R.drawable.ic_check : R.drawable.ic_close);
            h.icon.setColorFilter(ContextCompat.getColor(c,
                    taken ? R.color.status_taken : R.color.status_skipped));
            h.itemView.setContentDescription(e.name + ", " + dose + ", " + when + ", " + status);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView name, detail, status;
            final android.widget.ImageView icon;

            VH(View v) {
                super(v);
                name = v.findViewById(R.id.name);
                detail = v.findViewById(R.id.detail);
                status = v.findViewById(R.id.status);
                icon = v.findViewById(R.id.icon);
            }
        }
    }
}
