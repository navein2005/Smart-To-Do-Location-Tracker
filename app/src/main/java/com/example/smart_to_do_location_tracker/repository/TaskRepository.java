package com.example.smart_to_do_location_tracker.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.smart_to_do_location_tracker.database.AppDatabase;
import com.example.smart_to_do_location_tracker.database.Task;
import com.example.smart_to_do_location_tracker.database.TaskDao;
import com.example.smart_to_do_location_tracker.database.LocationEntity;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class TaskRepository {
    private TaskDao taskDao;
    private LiveData<List<Task>> allActiveTasks;
    private LiveData<List<LocationEntity>> allLocations;
    private ExecutorService executorService;

    public TaskRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application.getApplicationContext());
        taskDao = db.taskDao();
        allActiveTasks = taskDao.getAllActiveTasks();
        allLocations = taskDao.getAllLocations();
        executorService = Executors.newFixedThreadPool(4); // Increased pool size for background tasks
    }

    public LiveData<List<Task>> getAllActiveTasks() {
        return allActiveTasks;
    }

    public LiveData<List<LocationEntity>> getAllLocations() {
        return allLocations;
    }

    /**
     * THIS IS THE FIX:
     * This method now correctly passes all three required arguments (taskId, isCompleted, and
     * the lastCompletedTimestamp) to the DAO, matching the interface you defined.
     */
    public void updateTask(Task task) {
        executorService.execute(() -> {
            taskDao.updateTaskCompletion(task.taskId, task.isCompleted, task.lastCompletedTimestamp);
        });
    }

    public void insertTask(Task task, Runnable onComplete) {
        executorService.execute(() -> {
            taskDao.insertTask(task);
            if (onComplete != null) onComplete.run();
        });
    }

    public void insertLocation(LocationEntity location, InsertLocationCallback callback) {
        executorService.execute(() -> {
            long newId = taskDao.insertLocation(location);
            callback.onLocationInserted(newId);
        });
    }

    public interface InsertLocationCallback {
        void onLocationInserted(long id);
    }

    // --- Recurrence Methods ---

    /**
     * Synchronously fetches tasks that are due for recurrence.
     * This method MUST be called from a background thread (like a Worker).
     */
    public List<Task> getRecurrentTasksDue() {
        // We use a Callable to synchronously get the result from the executor thread
        Callable<List<Task>> callable = () -> taskDao.getTasksToReset();
        Future<List<Task>> future = executorService.submit(callable);
        try {
            return future.get();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Resets a specific task to be active again.
     */
    public void resetRecurrentTask(long taskId) {
        executorService.execute(() -> {
            taskDao.resetRecurrentTask(taskId);
        });
    }
}

