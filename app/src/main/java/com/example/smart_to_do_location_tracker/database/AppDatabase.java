package com.example.smart_to_do_location_tracker.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

// FIX 1: Database version is incremented to 3 to reflect all schema changes
// (timestamps, recurrence, time windows, etc.)
@Database(entities = {Task.class, LocationEntity.class}, version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract TaskDao taskDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    // FIX 2: Use the provided context directly, NOT context.getApplicationContext().
                                    // This ensures the context is valid when called from a background Worker.
                                    context,
                                    AppDatabase.class,
                                    "smart_task_database"
                            )
                            // FIX 1 (cont.): Add fallback migration to handle version change
                            // This will delete the old database and create the new one.
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}

