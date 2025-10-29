package com.example.smart_to_do_location_tracker;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smart_to_do_location_tracker.database.Task;
import com.example.smart_to_do_location_tracker.viewmodel.TaskViewModel;
import com.example.smart_to_do_location_tracker.workers.RecurrenceWorker; // WORKER IMPORT
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import androidx.work.ExistingPeriodicWorkPolicy; // WORK MANAGER IMPORTS
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit; // WORK MANAGER IMPORTS

public class MainActivity extends AppCompatActivity implements TaskAdapter.OnItemClickListener {

    private TaskViewModel taskViewModel;
    private static final int FINE_LOCATION_REQUEST_CODE = 1001;
    private static final int BACKGROUND_LOCATION_REQUEST_CODE = 1002;
    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        requestLocationPermissions();
        scheduleRecurrenceCheck(); // Start the background recurrence check

        // 1. Setup RecyclerView and Adapter
        RecyclerView recyclerView = findViewById(R.id.recycler_view_tasks);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        final TaskAdapter taskAdapter = new TaskAdapter(this);
        recyclerView.setAdapter(taskAdapter);
        taskAdapter.setOnItemClickListener(this);

        // 2. Setup ViewModel and LiveData Observer
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        taskViewModel.getAllActiveTasks().observe(this, tasks -> {
            Log.d(TAG, "Received " + tasks.size() + " active tasks.");
            taskAdapter.setTasks(tasks);
        });

        // 3. Setup FAB
        FloatingActionButton fab = findViewById(R.id.fab_add_task);
        fab.setOnClickListener(view -> {
            startActivity(new Intent(MainActivity.this, AddTaskActivity.class));
        });
    }

    /**
     * Schedules the RecurrenceWorker to run once every 24 hours.
     * WorkManager is used to ensure the job runs reliably in the background.
     */
    private void scheduleRecurrenceCheck() {
        // Run the worker every 24 hours (Minimum interval allowed is 15 minutes)
        PeriodicWorkRequest recurrenceWorkRequest =
                new PeriodicWorkRequest.Builder(
                        RecurrenceWorker.class, 24, TimeUnit.HOURS)
                        .setInitialDelay(5, TimeUnit.MINUTES) // Add a slight delay at app launch
                        .build();

        // Enqueue the work. KEEP ensures that if the app is restarted, we don't duplicate the job.
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "RecurrenceCheck",
                ExistingPeriodicWorkPolicy.KEEP,
                recurrenceWorkRequest);

        Log.i("Worker", "Recurrence worker scheduled.");
    }

    // --- TaskAdapter.OnItemClickListener Implementation ---
    @Override
    public void onTaskChecked(Task task, boolean isChecked) {
        task.isCompleted = isChecked;

        // If task is being marked complete, set the lastCompletedTimestamp (for recurrence)
        if (isChecked) {
            task.lastCompletedTimestamp = System.currentTimeMillis();
            Toast.makeText(this, task.description + " completed! Will repeat in " + task.recurrenceDays + " day(s).", Toast.LENGTH_LONG).show();
        } else {
            task.lastCompletedTimestamp = 0; // Reset if unmarked
        }

        taskViewModel.updateTask(task);
    }

    // --- Location Permission Logic ---

    private void requestLocationPermissions() {
        // 1. Request ACCESS_FINE_LOCATION (Foreground Location)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, FINE_LOCATION_REQUEST_CODE);
        } else {
            // 2. Request ACCESS_BACKGROUND_LOCATION (Crucial for Geofencing on Android 10+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Geofencing requires 'Allow all the time' location access.", Toast.LENGTH_LONG).show();
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, BACKGROUND_LOCATION_REQUEST_CODE);
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == FINE_LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Fine location granted, now request background location
                requestLocationPermissions();
            } else {
                Toast.makeText(this, "Fine Location permission is required for tasks to trigger.", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == BACKGROUND_LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Location Tracking is now fully active!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Background location denied. Geofencing may not work when the app is closed.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
