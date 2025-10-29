package com.example.smart_to_do_location_tracker;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import android.os.Bundle;
import android.content.Intent;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TimePicker;
import android.widget.Toast;
import android.app.TimePickerDialog;
import java.text.DecimalFormat;

import com.example.smart_to_do_location_tracker.database.LocationEntity;
import com.example.smart_to_do_location_tracker.database.Task;
import com.example.smart_to_do_location_tracker.viewmodel.TaskViewModel;
import com.google.android.gms.location.Geofence;
import com.google.android.material.textfield.TextInputLayout; // NEW IMPORT

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddTaskActivity extends AppCompatActivity {
    private TaskViewModel taskViewModel;
    private EditText etDescription;
    private AutoCompleteTextView actvLocation;
    private AutoCompleteTextView actvRecurrence;
    private RadioGroup radioGroupTrigger;
    private Button btnStartTime;
    private Button btnEndTime;

    // Hidden data fields
    private double newLat = 0.0;
    private double newLng = 0.0;
    private float newRadius = 200f;
    private String newLocationName = "";

    // Time and Recurrence fields
    private int startMinutes = 0; // Default: Anytime (00:00)
    private int endMinutes = 1439; // Default: Anytime (23:59)
    private int recurrenceDays = 0; // Default: No Recurrence
    private List<LocationEntity> savedLocations = new ArrayList<>();

    // Mapping recurrence text to days (for recurrence dropdown)
    private final Map<String, Integer> recurrenceMap = new HashMap<>();

    // Activity Result Launcher for Map Screen
    private final ActivityResultLauncher<Intent> mapResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    newLat = data.getDoubleExtra("lat", 0.0);
                    newLng = data.getDoubleExtra("lng", 0.0);
                    newRadius = data.getFloatExtra("radius", 0f);
                    newLocationName = data.getStringExtra("name");

                    Toast.makeText(this, "Location set to: " + newLocationName, Toast.LENGTH_SHORT).show();
                    actvLocation.setText(newLocationName, false); // Display the new location name without firing Autocomplete
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);

        etDescription = findViewById(R.id.edit_text_task_description);
        actvLocation = findViewById(R.id.actv_location);
        actvRecurrence = findViewById(R.id.actv_recurrence);
        radioGroupTrigger = findViewById(R.id.radio_group_trigger_type);
        Button btnNewLocation = findViewById(R.id.button_new_location);
        Button btnSaveTask = findViewById(R.id.button_save_task);
        btnStartTime = findViewById(R.id.button_start_time);
        btnEndTime = findViewById(R.id.button_end_time);

        // --- INITIALIZE RECURRENCE LOGIC ---
        initializeRecurrenceMap();
        setupRecurrenceDropdown();

        // --- AUTOSUGGEST & LOCATION OBSERVATION ---
        taskViewModel.getAllLocations().observe(this, locations -> {
            savedLocations = locations;
            List<String> locationNames = new ArrayList<>();
            for (LocationEntity loc : locations) {
                locationNames.add(loc.name);
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    AddTaskActivity.this,
                    android.R.layout.simple_dropdown_item_1line,
                    locationNames
            );
            actvLocation.setAdapter(adapter);

            // Show dropdown list when focused, provided there are items
            actvLocation.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus && adapter.getCount() > 0) {
                    actvLocation.showDropDown();
                }
            });
        });

        // FIX: Handle selection of an existing location from the suggestions list
        actvLocation.setOnItemClickListener((parent, view, position, id) -> {
            String selectedName = (String) parent.getItemAtPosition(position);
            LocationEntity selectedLoc = null;

            for (LocationEntity loc : savedLocations) {
                if (loc.name.equals(selectedName)) {
                    selectedLoc = loc;
                    break;
                }
            }

            if (selectedLoc != null) {
                newLocationName = selectedLoc.name;
                newLat = selectedLoc.latitude;
                newLng = selectedLoc.longitude;
                newRadius = selectedLoc.radius;
                Toast.makeText(AddTaskActivity.this, "Existing location loaded.", Toast.LENGTH_SHORT).show();
            }
        });

        // --- TIME PICKER SETUP ---
        btnStartTime.setOnClickListener(v -> showTimePicker(true));
        btnEndTime.setOnClickListener(v -> showTimePicker(false));

        // --- BUTTON LISTENERS ---
        btnNewLocation.setOnClickListener(v -> {
            mapResultLauncher.launch(new Intent(AddTaskActivity.this, SelectLocationActivity.class));
        });

        btnSaveTask.setOnClickListener(v -> saveTask());
    }

    private void initializeRecurrenceMap() {
        recurrenceMap.put("Do not repeat", 0);
        recurrenceMap.put("Every Day", 1);
        recurrenceMap.put("Every 2 Days", 2);
        recurrenceMap.put("Every Week", 7);
        recurrenceMap.put("Every 2 Weeks", 14);
    }

    private void setupRecurrenceDropdown() {
        List<String> recurrenceOptions = new ArrayList<>(recurrenceMap.keySet());
        ArrayAdapter<String> recurrenceAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                recurrenceOptions
        );
        actvRecurrence.setAdapter(recurrenceAdapter);

        // Set default value and listener
        actvRecurrence.setText("Do not repeat", false);
        actvRecurrence.setOnItemClickListener((parent, view, position, id) -> {
            String selectedOption = (String) parent.getItemAtPosition(position);
            recurrenceDays = recurrenceMap.getOrDefault(selectedOption, 0);
        });

        // Show dropdown list when focused
        actvRecurrence.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && recurrenceAdapter.getCount() > 0) {
                actvRecurrence.showDropDown();
            }
        });
    }

    /**
     * Displays a TimePickerDialog and updates the time variables.
     */
    private void showTimePicker(final boolean isStartTime) {
        final Calendar c = Calendar.getInstance();
        int hour = isStartTime ? startMinutes / 60 : endMinutes / 60;
        int minute = isStartTime ? startMinutes % 60 : endMinutes % 60;

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minuteOfHour) -> {
                    int totalMinutes = (hourOfDay * 60) + minuteOfHour;
                    DecimalFormat formatter = new DecimalFormat("00");
                    String formattedTime = hourOfDay + ":" + formatter.format(minuteOfHour);

                    if (isStartTime) {
                        startMinutes = totalMinutes;
                        btnStartTime.setText("Start: " + formattedTime);
                    } else {
                        endMinutes = totalMinutes;
                        btnEndTime.setText("End: " + formattedTime);
                    }
                }, hour, minute, true); // true for 24-hour clock

        timePickerDialog.setTitle(isStartTime ? "Select Start Time" : "Select End Time");
        timePickerDialog.show();
    }

    private void saveTask() {
        String description = etDescription.getText().toString().trim();
        newLocationName = actvLocation.getText().toString().trim();

        if (description.isEmpty() || newLocationName.isEmpty()) {
            Toast.makeText(this, "Please fill in description and set a location.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check 1: Ensure coordinates are set (mandatory for Geofencing)
        if (newLat == 0.0 || newLng == 0.0) {
            Toast.makeText(this, "Location coordinates not set. Please define the location on the map.", Toast.LENGTH_LONG).show();
            return;
        }

        // Check 2: Ensure end time is after start time (if they modified the times)
        // If the user used defaults (0 and 1439), skip this check.
        if (startMinutes > endMinutes && (startMinutes != 0 || endMinutes != 1439)) {
            Toast.makeText(this, "Error: Start Time must be before End Time.", Toast.LENGTH_LONG).show();
            return;
        }

        int transitionType = radioGroupTrigger.getCheckedRadioButtonId() == R.id.radio_enter ?
                Geofence.GEOFENCE_TRANSITION_ENTER : Geofence.GEOFENCE_TRANSITION_EXIT;

        // Create Location and Task objects
        LocationEntity newLocation = new LocationEntity();
        newLocation.name = newLocationName;
        newLocation.latitude = newLat;
        newLocation.longitude = newLng;
        newLocation.radius = newRadius;

        Task newTask = new Task();
        newTask.description = description;
        newTask.isCompleted = false;

        // ADVANCED FIELDS
        newTask.startTimeMinutes = startMinutes;
        newTask.endTimeMinutes = endMinutes;
        newTask.recurrenceDays = recurrenceDays; // Save the selected recurrence schedule

        // Insert Location, Task, and register Geofence via ViewModel
        taskViewModel.insertLocationAndTask(newLocation, newTask, transitionType);

        Toast.makeText(this, "Smart Task Saved and Tracking!", Toast.LENGTH_SHORT).show();
        finish();
    }
}
