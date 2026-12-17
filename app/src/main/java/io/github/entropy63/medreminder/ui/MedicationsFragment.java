package io.github.entropy63.medreminder.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import io.github.entropy63.medreminder.R;
import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.Medication;

/** All medications; tap one to edit it. */
public class MedicationsFragment extends Fragment {
    private final Adapter adapter = new Adapter();
    private TextView empty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list, container, false);
        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        empty = v.findViewById(R.id.empty);
        empty.setText(R.string.empty_meds);
        v.findViewById(R.id.summary).setVisibility(View.GONE);
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppDatabase.get(requireContext()).dao().observeAll().observe(getViewLifecycleOwner(), meds -> {
            adapter.submit(meds);
            empty.setVisibility(meds.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private static class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private List<Medication> items = new ArrayList<>();

        void submit(List<Medication> m) {
            items = m;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_medication, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Medication m = items.get(position);
            Context c = h.itemView.getContext();
            h.name.setText(m.name);
            h.dose.setText(m.getDoseLabel());
            List<String> times = new ArrayList<>();
            for (int minute : m.getTimeList()) times.add(TimeFormat.format(c, minute));
            String schedule = times.isEmpty() ? c.getString(R.string.no_times)
                    : String.join(", ", times);
            if (!m.active) schedule = c.getString(R.string.paused_prefix, schedule);
            h.schedule.setText(schedule);
            h.itemView.setAlpha(m.active ? 1f : 0.6f);
            h.itemView.setContentDescription(c.getString(R.string.cd_med_row,
                    m.name, m.getDoseLabel(), schedule));
            h.itemView.setOnClickListener(v -> c.startActivity(new Intent(c, EditMedicationActivity.class)
                    .putExtra(EditMedicationActivity.EXTRA_ID, m.id)));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView name, dose, schedule;

            VH(View v) {
                super(v);
                name = v.findViewById(R.id.name);
                dose = v.findViewById(R.id.dose);
                schedule = v.findViewById(R.id.schedule);
            }
        }
    }
}
