package io.github.entropy63.medreminder.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Records whether a scheduled dose was taken or skipped. */
@Entity(tableName = "dose_logs",
        foreignKeys = @ForeignKey(entity = Medication.class,
                parentColumns = "id",
                childColumns = "medicationId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"medicationId", "scheduledAt"}, unique = true)})
public class DoseLog {
    public static final String TAKEN = "TAKEN";
    public static final String SKIPPED = "SKIPPED";

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long medicationId;

    /** The scheduled dose time, epoch millis. */
    public long scheduledAt;

    /** When the user responded, epoch millis. */
    public long loggedAt;

    @NonNull
    public String status = TAKEN;
}
