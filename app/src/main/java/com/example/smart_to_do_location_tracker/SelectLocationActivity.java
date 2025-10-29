package com.example.smart_to_do_location_tracker;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color; // NEW IMPORT
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.Circle; // NEW IMPORT
import com.google.android.gms.maps.model.CircleOptions; // NEW IMPORT
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class SelectLocationActivity extends AppCompatActivity implements OnMapReadyCallback {
    private GoogleMap mMap;
    private LatLng selectedLatLng;
    private EditText etLocationName;
    private EditText etSearchLocation;
    private Button btnConfirm;
    private TextView tvRadiusLabel;
    private SeekBar seekBarRadius;
    private float currentRadius = 200f;

    private Circle geofenceCircle; // NEW: Object to hold the visual circle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_location);

        etLocationName = findViewById(R.id.edit_text_location_name);
        etSearchLocation = findViewById(R.id.edit_text_search_location);
        btnConfirm = findViewById(R.id.button_confirm_location);
        tvRadiusLabel = findViewById(R.id.text_view_radius_label);
        seekBarRadius = findViewById(R.id.seek_bar_radius);

        // Ensure the initial radius label is set
        tvRadiusLabel.setText("Geofence Radius: " + currentRadius + "m");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map_fragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Setup listener for the 'Search' action on the keyboard
        etSearchLocation.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        // Setup SeekBar listener for dynamic radius control
        seekBarRadius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentRadius = (float) progress;
                tvRadiusLabel.setText("Geofence Radius: " + progress + "m");

                // NEW LOGIC: Update the visual circle size dynamically
                if (geofenceCircle != null) {
                    geofenceCircle.setRadius(currentRadius);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnConfirm.setOnClickListener(v -> saveLocationAndFinish());
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setMapToolbarEnabled(true);
        mMap.getUiSettings().setMyLocationButtonEnabled(true);

        // Enable My Location Layer (Blue Dot)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        }

        // Default map focus (Kuala Lumpur example)
        LatLng defaultLocation = new LatLng(3.1390, 101.6869);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 12));

        // Listener for Pinning (Long-press)
        mMap.setOnMapLongClickListener(latLng -> {
            mMap.clear();
            selectedLatLng = latLng;
            mMap.addMarker(new MarkerOptions().position(latLng).title("Trigger Point"));
            btnConfirm.setEnabled(true);

            drawGeofenceCircle(latLng, currentRadius); // NEW: Draw the circle

            Toast.makeText(SelectLocationActivity.this, "Pin placed! Name the location.", Toast.LENGTH_SHORT).show();
            tryAutoFillLocationName(latLng);
        });
    }

    /**
     * NEW METHOD: Draws or updates the translucent circle on the map.
     */
    private void drawGeofenceCircle(LatLng center, float radius) {
        if (geofenceCircle != null) {
            geofenceCircle.remove();
        }

        CircleOptions circleOptions = new CircleOptions()
                .center(center)
                .radius(radius) // Radius is in meters
                .strokeColor(Color.argb(50, 70, 70, 70)) // Light gray stroke
                .fillColor(Color.argb(70, 150, 150, 250)) // Light blue translucent fill
                .strokeWidth(2);

        geofenceCircle = mMap.addCircle(circleOptions);
    }

    /**
     * Executes Geocoder lookup based on text input (Search action).
     */
    private void performSearch() {
        String searchString = etSearchLocation.getText().toString().trim();
        if (searchString.isEmpty()) {
            Toast.makeText(this, "Please enter an address or location name.", Toast.LENGTH_SHORT).show();
            return;
        }

        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addressList = geocoder.getFromLocationName(searchString, 1);

            if (addressList != null && !addressList.isEmpty()) {
                Address address = addressList.get(0);
                LatLng searchLatLng = new LatLng(address.getLatitude(), address.getLongitude());

                // Clear existing markers/circles
                mMap.clear();

                // Move map and set marker
                mMap.addMarker(new MarkerOptions().position(searchLatLng).title(address.getAddressLine(0)));
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(searchLatLng, 15));

                // Draw the visual geofence boundary at the new location
                drawGeofenceCircle(searchLatLng, currentRadius);

                selectedLatLng = searchLatLng;
                etLocationName.setText(address.getAddressLine(0));
                btnConfirm.setEnabled(true);
                Toast.makeText(this, "Location found and marked!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Location not found.", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Geocoder service failed (Network/API issue).", Toast.LENGTH_SHORT).show();
        }
    }

    private void tryAutoFillLocationName(LatLng latLng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                etLocationName.setText(address.getAddressLine(0));
            }
        } catch (IOException e) {
            // Ignore error
        }
    }

    private void saveLocationAndFinish() {
        if (selectedLatLng != null && !etLocationName.getText().toString().isEmpty()) {
            Intent resultIntent = new Intent();
            resultIntent.putExtra("lat", selectedLatLng.latitude);
            resultIntent.putExtra("lng", selectedLatLng.longitude);
            resultIntent.putExtra("radius", currentRadius);
            resultIntent.putExtra("name", etLocationName.getText().toString());
            setResult(RESULT_OK, resultIntent);
            finish();
        } else {
            Toast.makeText(this, "Please name the location and select a pin.", Toast.LENGTH_SHORT).show();
        }
    }
}
