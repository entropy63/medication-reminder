package io.github.entropy63.medreminder.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Medication.class, DoseLog.class}, version = 1, exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase instance;

    /** Single background thread for all database writes and alarm work. */
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    public abstract MedicationDao dao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "medreminder.db").build();
                }
            }
        }
        return instance;
    }
}
