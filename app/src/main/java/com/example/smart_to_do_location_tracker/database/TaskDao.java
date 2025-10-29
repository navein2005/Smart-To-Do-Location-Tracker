package com.example.smart_to_do_location_tracker.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.RawQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import java.util.List;

@Dao
public interface TaskDao {

    // --- Task Queries ---

    @Insert
    void insertTask(Task task);

    @Query("SELECT * FROM tasks WHERE isCompleted = 0")
    LiveData<List<Task>> getAllActiveTasks();

    /**
     * THIS IS THE FIX:
     * The method signature (long locationId) now matches the
     * bind variable (:locationId) in the @Query annotation.
     */
    @Query("SELECT * FROM tasks WHERE associatedLocationId = :locationId AND isCompleted = 0")
    List<Task> getTasksByLocation(long locationId);

    @Query("UPDATE tasks SET isCompleted = :isComplete, lastCompletedTimestamp = :timestamp WHERE taskId = :taskId")
    void updateTaskCompletion(long taskId, boolean isComplete, long timestamp);

    @Query("UPDATE tasks SET lastNotifiedTimestamp = :timestamp WHERE taskId = :taskId")
    void updateNotificationTimestamp(long taskId, long timestamp);

    // --- Recurrence Queries ---

    /**
     * Finds tasks that are completed (isCompleted = 1) AND are recurring (recurrenceDays > 0)
     * AND were completed more than [recurrenceDays] ago.
     */
    @Query("SELECT * FROM tasks WHERE isCompleted = 1 AND recurrenceDays > 0 AND " +
            "((strftime('%s','now') * 1000) - lastCompletedTimestamp) > (recurrenceDays * 86400000)")
    List<Task> getTasksToReset();

    /**
     * Resets a recurrent task by marking it as not complete and resetting its timestamps.
     */
    @Query("UPDATE tasks SET isCompleted = 0, lastNotifiedTimestamp = 0, lastCompletedTimestamp = 0 WHERE taskId = :taskId")
    void resetRecurrentTask(long taskId);

    // --- Location Queries ---

    @Insert
    long insertLocation(LocationEntity location);

    @Query("SELECT * FROM locations")
    LiveData<List<LocationEntity>> getAllLocations();
}

