package com.example.smart_to_do_location_tracker.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.example.smart_to_do_location_tracker.database.Task;
import com.example.smart_to_do_location_tracker.database.LocationEntity;
import com.example.smart_to_do_location_tracker.repository.TaskRepository;
import com.example.smart_to_do_location_tracker.utils.GeofenceHelper;

import java.util.List;

public class TaskViewModel extends AndroidViewModel {
    private TaskRepository repository;
    private LiveData<List<Task>> allActiveTasks;
    private LiveData<List<LocationEntity>> allLocations; // Field to hold all locations

    public TaskViewModel(@NonNull Application application) {
        super(application);
        repository = new TaskRepository(application);
        allActiveTasks = repository.getAllActiveTasks();
        allLocations = repository.getAllLocations(); // Fetches LiveData from Repository
    }

    public LiveData<List<Task>> getAllActiveTasks() {
        return allActiveTasks;
    }

    /**
     * Exposes the LiveData list of all saved LocationEntity objects for the Autocomplete.
     */
    public LiveData<List<LocationEntity>> getAllLocations() {
        return allLocations;
    }

    /** Called by MainActivity when a task's completion status changes. */
    public void updateTask(Task task) {
        repository.updateTask(task);
    }

    /** Called by AddTaskActivity to save a new location/task and register the geofence. */
    public void insertLocationAndTask(LocationEntity location, Task task, int transitionType) {
        // 1. Set creation timestamp (required for advanced filtering/priority check)
        task.createdTimestamp = System.currentTimeMillis();

        // 2. Insert the new location to get its unique ID
        repository.insertLocation(location, id -> {
            // 3. Once ID is known: update the foreign key and the location object
            location.setLocationId(id);
            task.associatedLocationId = id;

            // 4. Save the task
            repository.insertTask(task, () -> {
                // 5. Activate the Geofence on the background thread
                new GeofenceHelper(getApplication()).addGeofence(location, transitionType);
            });
        });
    }
}
