package com.example.smart_to_do_location_tracker.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "locations")
public class LocationEntity {
    @PrimaryKey(autoGenerate = true)
    public long locationId;
    public String name;
    public double latitude;
    public double longitude;
    public float radius;
    // Getters and Setters (omitted for brevity)
    public LocationEntity setLocationId(long id) {
        this.locationId = id;
        return this;
    }
}