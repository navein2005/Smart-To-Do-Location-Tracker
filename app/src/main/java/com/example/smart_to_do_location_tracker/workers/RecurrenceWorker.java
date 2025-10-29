package com.example.smart_to_do_location_tracker.workers;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.smart_to_do_location_tracker.database.Task;
import com.example.smart_to_do_location_tracker.repository.TaskRepository;

import java.util.List;

/**
 * A background worker (managed by WorkManager) that periodically checks for
 * completed recurrent tasks that are due to be reactivated.
 */
public class RecurrenceWorker extends Worker {

    private TaskRepository repository;
    private static final String TAG = "RecurrenceWorker";

    /**
     * Constructor for the RecurrenceWorker.
     * @param context The application context.
     * @param params Parameters for the worker.
     */
    public RecurrenceWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params) {
        super(context, params);

        // FIX: Use the Worker's built-in getApplicationContext() method.
        // This safely gets the Application context for the repository,
        // resolving the NullPointerException crash.
        repository = new TaskRepository((Application) getApplicationContext());
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.i(TAG, "Starting periodic recurrence check...");

        try {
            // This is a synchronous call that runs on the worker's background thread.
            List<Task> tasksToReset = repository.getRecurrentTasksDue();

            if (tasksToReset == null || tasksToReset.isEmpty()) {
                Log.i(TAG, "No recurrent tasks found due for reactivation.");
                return Result.success();
            }

            Log.i(TAG, "Found " + tasksToReset.size() + " tasks to reactivate.");

            // Reactivate each task
            for (Task task : tasksToReset) {
                repository.resetRecurrentTask(task.taskId);
                Log.i(TAG, "Task " + task.taskId + " (" + task.description + ") has been reactivated.");
            }

            return Result.success();

        } catch (Exception e) {
            Log.e(TAG, "Error during recurrence check", e);
            return Result.failure();
        }
    }
}

