package com.example.smart_to_do_location_tracker.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks")
public class Task {
    @PrimaryKey(autoGenerate = true)
    public int taskId;
    public String description;
    public long associatedLocationId;
    public boolean isCompleted;
    public long createdTimestamp;
    public long lastNotifiedTimestamp;
    public int startTimeMinutes;
    public int endTimeMinutes;

    // ADVANCED FEATURE: Recurrence fields
    public int recurrenceDays; // 0 for none, 1 for daily, 7 for weekly, etc.
    public long lastCompletedTimestamp; // Tracks when the task was last finished

    // Getters and Setters (omitted for brevity)
    public LocationEntity setLocationId(long id) {
        // This setter method should ideally be in LocationEntity, but included here
        // for completeness if the object is being used in a chain.
        // Assuming this is actually a getter/setter helper for the location object.
        return null;
    }
}
