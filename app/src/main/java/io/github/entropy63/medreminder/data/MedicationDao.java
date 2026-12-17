package io.github.entropy63.medreminder.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface MedicationDao {
    @Query("SELECT * FROM medications ORDER BY name COLLATE NOCASE")
    LiveData<List<Medication>> observeAll();

    @Query("SELECT * FROM medications WHERE active = 1")
    List<Medication> getActive();

    @Query("SELECT * FROM medications")
    List<Medication> getAll();

    @Query("SELECT * FROM medications WHERE id = :id")
    Medication getById(long id);

    @Insert
    long insert(Medication medication);

    @Update
    void update(Medication medication);

    @Delete
    void delete(Medication medication);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertLog(DoseLog log);

    @Query("SELECT * FROM dose_logs WHERE medicationId = :medicationId AND scheduledAt = :scheduledAt")
    DoseLog getLog(long medicationId, long scheduledAt);

    @Query("DELETE FROM dose_logs WHERE medicationId = :medicationId AND scheduledAt = :scheduledAt")
    void deleteLog(long medicationId, long scheduledAt);

    @Query("SELECT * FROM dose_logs WHERE scheduledAt >= :from AND scheduledAt < :to")
    LiveData<List<DoseLog>> observeLogsBetween(long from, long to);

    @Query("SELECT l.id, l.scheduledAt, l.loggedAt, l.status, m.name, m.dose, m.unit "
            + "FROM dose_logs l JOIN medications m ON m.id = l.medicationId "
            + "WHERE l.scheduledAt >= :since ORDER BY l.scheduledAt DESC")
    LiveData<List<HistoryEntry>> observeHistory(long since);
}
