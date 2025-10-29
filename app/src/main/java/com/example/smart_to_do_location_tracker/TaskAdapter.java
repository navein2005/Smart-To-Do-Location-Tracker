package com.example.smart_to_do_location_tracker;

import android.content.Context;
import android.graphics.Paint;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.smart_to_do_location_tracker.database.Task;
import com.example.smart_to_do_location_tracker.database.LocationEntity;

import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {
    private List<Task> tasks;
    private final LayoutInflater inflater;
    private OnItemClickListener listener;

    // Interface to communicate click events back to MainActivity
    public interface OnItemClickListener {
        void onTaskChecked(Task task, boolean isChecked);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public TaskAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Uses the item_task.xml layout
        View itemView = inflater.inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task currentTask = tasks.get(position);
        holder.tvDescription.setText(currentTask.description);
        holder.cbComplete.setChecked(currentTask.isCompleted);

        // Indicate Completion Visually
        if (currentTask.isCompleted) {
            holder.tvDescription.setPaintFlags(holder.tvDescription.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.tvDescription.setPaintFlags(holder.tvDescription.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        }

        // Display Location ID as a Placeholder
        String locationText = "Trigger ID: " + currentTask.associatedLocationId;
        holder.tvLocationTrigger.setText(locationText);

        // Set listener for Checkbox click
        holder.cbComplete.setOnClickListener(v -> {
            if (listener != null) {
                // Pass the task object and its new state back to MainActivity
                listener.onTaskChecked(currentTask, holder.cbComplete.isChecked());
            }
        });

        // Optional: Handle item clicks for editing/details (currently commented out)
        // holder.itemView.setOnClickListener(v -> { /* Implement detail view launch */ });
    }

    public void setTasks(List<Task> tasks) {
        this.tasks = tasks;
        notifyDataSetChanged();
        Log.d("TaskAdapter", "Received " + (tasks != null ? tasks.size() : 0) + " tasks.");
    }

    @Override
    public int getItemCount() {
        return tasks != null ? tasks.size() : 0;
    }

    public static class TaskViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDescription;
        final TextView tvLocationTrigger;
        final CheckBox cbComplete;

        private TaskViewHolder(View itemView) {
            super(itemView);
            tvDescription = itemView.findViewById(R.id.text_view_description);
            tvLocationTrigger = itemView.findViewById(R.id.text_view_location_trigger);
            cbComplete = itemView.findViewById(R.id.checkbox_complete);
        }
    }
}
