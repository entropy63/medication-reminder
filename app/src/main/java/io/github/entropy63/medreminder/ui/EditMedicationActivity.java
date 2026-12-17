package io.github.entropy63.medreminder.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.ArrayList;
import java.util.List;

import io.github.entropy63.medreminder.R;
import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.Medication;
import io.github.entropy63.medreminder.data.MedicationDao;
import io.github.entropy63.medreminder.reminders.ReminderScheduler;
import io.github.entropy63.medreminder.util.TimeUtils;

/** Add a new medication, or edit / pause / delete an existing one. */
public class EditMedicationActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "medication_id";
    private static final String STATE_TIMES = "times";

    private TextInputLayout nameLayout, doseLayout;
    private TextInputEditText nameInput, doseInput, notesInput;
    private AutoCompleteTextView unitInput;
    private MaterialSwitch activeSwitch;
    private ChipGroup timeChips;
    private TextView timesError;

    private Medication existing;
    private final List<Integer> times = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_medication);
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        nameLayout = findViewById(R.id.name_layout);
        doseLayout = findViewById(R.id.dose_layout);
        nameInput = findViewById(R.id.name_input);
        doseInput = findViewById(R.id.dose_input);
        unitInput = findViewById(R.id.unit_input);
        notesInput = findViewById(R.id.notes_input);
        activeSwitch = findViewById(R.id.active_switch);
        timeChips = findViewById(R.id.time_chips);
        timesError = findViewById(R.id.times_error);

        unitInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,
                getResources().getStringArray(R.array.units)));

        findViewById(R.id.add_time).setOnClickListener(v -> pickTime(-1));
        findViewById(R.id.save).setOnClickListener(v -> save());

        if (savedInstanceState != null) {
            times.addAll(savedInstanceState.getIntegerArrayList(STATE_TIMES));
            renderTimes();
        }

        long id = getIntent().getLongExtra(EXTRA_ID, -1);
        if (id > 0) {
            setTitle(R.string.title_edit);
            AppDatabase.IO.execute(() -> {
                Medication m = AppDatabase.get(this).dao().getById(id);
                runOnUiThread(() -> {
                    if (m == null) {
                        finish();
                        return;
                    }
                    existing = m;
                    invalidateOptionsMenu();
                    if (savedInstanceState == null) fill(m);
                });
            });
        } else {
            setTitle(R.string.title_add);
            if (savedInstanceState == null) {
                times.add(8 * 60); // sensible default: 8:00 AM
                renderTimes();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putIntegerArrayList(STATE_TIMES, new ArrayList<>(times));
    }

    private void fill(Medication m) {
        nameInput.setText(m.name);
        doseInput.setText(m.dose);
        unitInput.setText(m.unit, false);
        notesInput.setText(m.notes);
        activeSwitch.setChecked(m.active);
        times.clear();
        times.addAll(m.getTimeList());
        renderTimes();
    }

    private void renderTimes() {
        timeChips.removeAllViews();
        List<Integer> sorted = TimeUtils.sortedCopy(times);
        for (int i = 0; i < sorted.size(); i++) {
            int minute = sorted.get(i);
            String label = io.github.entropy63.medreminder.ui.TimeFormat.format(this, minute);
            Chip chip = new Chip(this);
            chip.setText(label);
            chip.setTextSize(18);
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.cd_remove_time, label));
            chip.setContentDescription(getString(R.string.cd_change_time, label));
            chip.setOnClickListener(v -> pickTime(minute));
            chip.setOnCloseIconClickListener(v -> {
                times.remove(Integer.valueOf(minute));
                renderTimes();
            });
            timeChips.addView(chip);
        }
        if (!times.isEmpty()) timesError.setVisibility(View.GONE);
    }

    /** Opens a time picker; replaces {@code oldMinute} if it is 0 or more, otherwise adds. */
    private void pickTime(int oldMinute) {
        int start = oldMinute >= 0 ? oldMinute : 9 * 60;
        boolean is24h = android.text.format.DateFormat.is24HourFormat(this);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(is24h ? TimeFormat.CLOCK_24H : TimeFormat.CLOCK_12H)
                .setHour(start / 60)
                .setMinute(start % 60)
                .setTitleText(R.string.pick_time)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            int minute = picker.getHour() * 60 + picker.getMinute();
            if (oldMinute >= 0) times.remove(Integer.valueOf(oldMinute));
            if (!times.contains(minute)) times.add(minute);
            renderTimes();
        });
        picker.show(getSupportFragmentManager(), "time");
    }

    private void save() {
        String name = text(nameInput);
        String dose = text(doseInput);
        boolean ok = true;
        nameLayout.setError(null);
        doseLayout.setError(null);
        if (TextUtils.isEmpty(name)) {
            nameLayout.setError(getString(R.string.error_name));
            ok = false;
        }
        if (TextUtils.isEmpty(dose)) {
            doseLayout.setError(getString(R.string.error_dose));
            ok = false;
        }
        if (times.isEmpty()) {
            timesError.setVisibility(View.VISIBLE);
            ok = false;
        }
        if (!ok) return;

        Medication m = existing != null ? existing : new Medication();
        List<Integer> oldTimes = existing != null ? existing.getTimeList() : new ArrayList<>();
        m.name = name;
        m.dose = dose;
        m.unit = unitInput.getText().toString().trim();
        m.notes = text(notesInput);
        m.active = activeSwitch.isChecked();
        m.times = TimeUtils.joinTimes(times);

        android.content.Context app = getApplicationContext();
        AppDatabase.IO.execute(() -> {
            MedicationDao dao = AppDatabase.get(app).dao();
            if (m.id == 0) {
                m.createdAt = System.currentTimeMillis();
                m.id = dao.insert(m);
            } else {
                dao.update(m);
            }
            ReminderScheduler.cancelMedication(app, m.id, oldTimes);
            ReminderScheduler.scheduleMedication(app, m);
        });
        finish();
    }

    private void confirmDelete() {
        if (existing == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.delete_title, existing.name))
                .setMessage(R.string.delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    Medication m = existing;
                    android.content.Context app = getApplicationContext();
                    AppDatabase.IO.execute(() -> {
                        ReminderScheduler.cancelMedication(app, m.id, m.getTimeList());
                        AppDatabase.get(app).dao().delete(m);
                    });
                    finish();
                })
                .show();
    }

    private static String text(TextView v) {
        return v.getText() == null ? "" : v.getText().toString().trim();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (existing != null) getMenuInflater().inflate(R.menu.edit_medication, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else if (item.getItemId() == R.id.action_delete) {
            confirmDelete();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
