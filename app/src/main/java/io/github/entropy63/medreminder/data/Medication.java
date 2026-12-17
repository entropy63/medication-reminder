package io.github.entropy63.medreminder.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.List;

import io.github.entropy63.medreminder.util.TimeUtils;

@Entity(tableName = "medications")
public class Medication {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    /** Amount per dose, for example "500" or "1". */
    @NonNull
    public String dose = "";

    /** Unit for the dose, for example "mg", "tablet", "ml". */
    @NonNull
    public String unit = "";

    @NonNull
    public String notes = "";

    /** Reminder times of day as minutes after midnight, stored as "480,1200". */
    @NonNull
    public String times = "";

    public boolean active = true;

    public long createdAt;

    public List<Integer> getTimeList() {
        return TimeUtils.parseTimes(times);
    }

    public String getDoseLabel() {
        if (unit.isEmpty()) return dose;
        if (dose.isEmpty()) return unit;
        return dose + " " + unit;
    }
}
