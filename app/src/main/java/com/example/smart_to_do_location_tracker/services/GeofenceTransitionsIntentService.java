package com.example.smart_to_do_location_tracker.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;
import androidx.core.app.NotificationCompat;

import com.example.smart_to_do_location_tracker.database.AppDatabase;
import com.example.smart_to_do_location_tracker.database.Task;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

import java.util.List;

public class GeofenceTransitionsIntentService extends JobIntentService {
    private static final int JOB_ID = 573;
    private static final String CHANNEL_ID = "Task_Alert_Channel";

    // Notification will be suppressed if one was sent in the last 6 hours (in milliseconds)
    private static final long NOTIFICATION_COOLDOWN_MS = 6 * 60 * 60 * 1000;

    // High priority alert if task is older than 24 hours (in milliseconds)
    private static final long HIGH_PRIORITY_TASK_AGE_MS = 24 * 60 * 60 * 1000;

    public static void enqueueWork(Context context, Intent intent) {
        enqueueWork(context, GeofenceTransitionsIntentService.class, JOB_ID, intent);
    }

    @Override
    protected void onHandleWork(@NonNull Intent intent) {
        GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);
        if (geofencingEvent.hasError()) {
            Log.e("GTS", "Geofencing error: " + geofencingEvent.getErrorCode());
            return;
        }

        int geofenceTransition = geofencingEvent.getGeofenceTransition();

        if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER) {
            List<Geofence> triggeringGeofences = geofencingEvent.getTriggeringGeofences();
            long currentTime = System.currentTimeMillis();

            for (Geofence geofence : triggeringGeofences) {
                String locationIdStr = geofence.getRequestId();
                long locationId = Long.parseLong(locationIdStr);

                // 1. Fetch tasks associated with this location ID
                List<Task> tasks = AppDatabase.getDatabase(getApplicationContext())
                        .taskDao()
                        .getTasksByLocation(locationId);

                if (!tasks.isEmpty()) {
                    // Check tasks for notification eligibility
                    for (Task task : tasks) {

                        // Check 1: Cooldown Filter
                        long timeSinceLastNotification = currentTime - task.lastNotifiedTimestamp;
                        boolean isOnCooldown = timeSinceLastNotification < NOTIFICATION_COOLDOWN_MS;

                        // Check 2: High Priority Override (is the task very old?)
                        long taskAge = currentTime - task.createdTimestamp;
                        boolean isHighPriority = taskAge > HIGH_PRIORITY_TASK_AGE_MS;

                        if (isOnCooldown && !isHighPriority) {
                            Log.d("GTS", "Task " + task.taskId + " on cooldown. Suppressing notification.");
                            continue; // Skip this task
                        }

                        // If not on cooldown OR if it's high priority, send notification
                        String locationName = task.description.split(" ")[0]; // Use first word of description as location hint
                        sendNotification(task, locationName, isHighPriority);

                        // Update the timestamp in the database to start the cooldown
                        AppDatabase.getDatabase(getApplicationContext()).taskDao()
                                .updateNotificationTimestamp(task.taskId, currentTime);
                    }
                }
            }
        }
    }

    private void sendNotification(Task task, String locationName, boolean isHighPriority) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Task Alerts", NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        String title = isHighPriority ? "🚨 URGENT TASK ALERT 🚨" : "Location Task: " + locationName;
        String content = task.description;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(isHighPriority ? NotificationCompat.PRIORITY_MAX : NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        // Notify using the Task ID as the unique identifier
        notificationManager.notify(task.taskId, builder.build());
    }
}