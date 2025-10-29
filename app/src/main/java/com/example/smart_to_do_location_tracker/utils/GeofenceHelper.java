package com.example.smart_to_do_location_tracker.utils; // <-- CORRECTED PACKAGE

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;

import com.example.smart_to_do_location_tracker.database.LocationEntity;
import com.example.smart_to_do_location_tracker.services.GeofenceTransitionsIntentService;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

public class GeofenceHelper {

    private GeofencingClient geofencingClient;
    private Context context;

    public GeofenceHelper(Context context) {
        this.context = context;
        geofencingClient = LocationServices.getGeofencingClient(context);
    }

    private Geofence getGeofence(LocationEntity location, int transitionType) {
        return new Geofence.Builder()
                .setRequestId(String.valueOf(location.locationId))
                .setCircularRegion(location.latitude, location.longitude, location.radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(transitionType)
                .setNotificationResponsiveness(5000)
                .build();
    }

    private GeofencingRequest getGeofencingRequest(Geofence geofence) {
        return new GeofencingRequest.Builder()
                .addGeofence(geofence)
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .build();
    }

    private PendingIntent getGeofencePendingIntent() {
        Intent intent = new Intent(context, GeofenceTransitionsIntentService.class);
        // FLAG_IMMUTABLE is required for Android 12+
        return PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public void addGeofence(LocationEntity location, int transitionType) {
        Geofence geofence = getGeofence(location, transitionType);
        GeofencingRequest geofencingRequest = getGeofencingRequest(geofence);
        PendingIntent pendingIntent = getGeofencePendingIntent();

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "Location permissions not granted! Cannot set geofence.", Toast.LENGTH_LONG).show();
            return;
        }

        geofencingClient.addGeofences(geofencingRequest, pendingIntent)
                .addOnSuccessListener(aVoid -> Log.d("Geofence", "Geofence Added for ID: " + location.locationId))
                .addOnFailureListener(e -> Log.e("Geofence", "Failed to add geofence", e));
    }
}