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

import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.entropy63.medreminder.R;
import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.DoseLog;
import io.github.entropy63.medreminder.data.Medication;
import io.github.entropy63.medreminder.reminders.DoseActionReceiver;
import io.github.entropy63.medreminder.util.TimeUtils;

/** Today's doses, in time order, each with Taken / Skip buttons. */
public class TodayFragment extends Fragment {
    private final DoseAdapter adapter = new DoseAdapter();
    private List<Medication> meds = new ArrayList<>();
    private Map<String, DoseLog> logs = new HashMap<>();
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
        empty.setText(R.string.empty_today);
        summary = v.findViewById(R.id.summary);
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppDatabase db = AppDatabase.get(requireContext());
        long now = System.currentTimeMillis();
        db.dao().observeAll().observe(getViewLifecycleOwner(), m -> {
            meds = m;
            rebuild();
        });
        db.dao().observeLogsBetween(TimeUtils.startOfDay(now), TimeUtils.startOfNextDay(now))
                .observe(getViewLifecycleOwner(), l -> {
                    Map<String, DoseLog> map = new HashMap<>();
                    for (DoseLog log : l) map.put(key(log.medicationId, log.scheduledAt), log);
                    logs = map;
                    rebuild();
                });
    }

    private static String key(long medId, long at) {
        return medId + "@" + at;
    }

    private void rebuild() {
        long now = System.currentTimeMillis();
        List<Dose> doses = new ArrayList<>();
        int taken = 0;
        for (Medication m : meds) {
            if (!m.active) continue;
            for (int minute : m.getTimeList()) {
                Dose d = new Dose();
                d.med = m;
                d.scheduledAt = TimeUtils.atMinuteOfDay(now, minute);
                d.log = logs.get(key(m.id, d.scheduledAt));
                if (d.log != null && DoseLog.TAKEN.equals(d.log.status)) taken++;
                doses.add(d);
            }
        }
        Collections.sort(doses, (a, b) -> Long.compare(a.scheduledAt, b.scheduledAt));
        adapter.submit(doses);
        empty.setVisibility(doses.isEmpty() ? View.VISIBLE : View.GONE);
        summary.setVisibility(doses.isEmpty() ? View.GONE : View.VISIBLE);
        summary.setText(getString(R.string.today_summary, taken, doses.size()));
    }

    static class Dose {
        Medication med;
        long scheduledAt;
        DoseLog log;
    }

    private void setStatus(Dose d, @Nullable String status) {
        Context app = requireContext().getApplicationContext();
        AppDatabase.IO.execute(() -> {
            if (status == null) {
                AppDatabase.get(app).dao().deleteLog(d.med.id, d.scheduledAt);
            } else {
                DoseActionReceiver.logDose(app, d.med.id, d.scheduledAt, status);
            }
        });
    }

    private class DoseAdapter extends RecyclerView.Adapter<DoseAdapter.VH> {
        private List<Dose> items = new ArrayList<>();

        void submit(List<Dose> d) {
            items = d;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_dose, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Dose d = items.get(position);
            Context c = h.itemView.getContext();
            String time = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(d.scheduledAt));
            h.time.setText(time);
            h.name.setText(d.med.name);
            h.dose.setText(d.med.getDoseLabel());

            String statusText;
            int color;
            if (d.log == null) {
                boolean overdue = d.scheduledAt < System.currentTimeMillis();
                statusText = c.getString(overdue ? R.string.status_overdue : R.string.status_upcoming);
                color = overdue ? R.color.status_overdue : R.color.status_upcoming;
            } else if (DoseLog.TAKEN.equals(d.log.status)) {
                statusText = c.getString(R.string.status_taken_at, DateFormat
                        .getTimeInstance(DateFormat.SHORT).format(new Date(d.log.loggedAt)));
                color = R.color.status_taken;
            } else {
                statusText = c.getString(R.string.status_skipped);
                color = R.color.status_skipped;
            }
            h.status.setText(statusText);
            h.status.setTextColor(ContextCompat.getColor(c, color));

            boolean pending = d.log == null;
            h.taken.setVisibility(pending ? View.VISIBLE : View.GONE);
            h.skip.setVisibility(pending ? View.VISIBLE : View.GONE);
            h.undo.setVisibility(pending ? View.GONE : View.VISIBLE);
            h.taken.setOnClickListener(v -> setStatus(d, DoseLog.TAKEN));
            h.skip.setOnClickListener(v -> setStatus(d, DoseLog.SKIPPED));
            h.undo.setOnClickListener(v -> setStatus(d, null));

            // Read the whole row as one sentence for screen readers.
            h.info.setContentDescription(c.getString(R.string.cd_dose_row,
                    d.med.name, d.med.getDoseLabel(), time, statusText));
            h.taken.setContentDescription(c.getString(R.string.cd_mark_taken, d.med.name, time));
            h.skip.setContentDescription(c.getString(R.string.cd_mark_skipped, d.med.name, time));
            h.undo.setContentDescription(c.getString(R.string.cd_undo, d.med.name, time));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final View info;
            final TextView time, name, dose, status;
            final MaterialButton taken, skip, undo;

            VH(View v) {
                super(v);
                info = v.findViewById(R.id.info);
                time = v.findViewById(R.id.time);
                name = v.findViewById(R.id.name);
                dose = v.findViewById(R.id.dose);
                status = v.findViewById(R.id.status);
                taken = v.findViewById(R.id.btn_taken);
                skip = v.findViewById(R.id.btn_skip);
                undo = v.findViewById(R.id.btn_undo);
            }
        }
    }
}
