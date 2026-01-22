package com.example.todoapp;

import androidx.appcompat.app.AppCompatActivity;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TabHost;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "todo_prefs";
    private static final String KEY_TASKS = "tasks";
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    private EditText editTextTask;
    private Button buttonAdd;
    private ListView listViewActive;
    private ListView listViewCompleted;

    private final ArrayList<Task> activeTasks = new ArrayList<>();
    private final ArrayList<Task> completedTasks = new ArrayList<>();
    private ArrayAdapter<Task> activeAdapter;
    private ArrayAdapter<Task> completedAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editTextTask = findViewById(R.id.editTextTask);
        buttonAdd = findViewById(R.id.buttonAdd);
        listViewActive = findViewById(R.id.listViewActive);
        listViewCompleted = findViewById(R.id.listViewCompleted);

        // Use a simple TabHost so we can show Active and Completed lists on separate tabs.
        TabHost tabHost = findViewById(android.R.id.tabhost);
        tabHost.setup();
        tabHost.addTab(tabHost.newTabSpec("active")
                .setIndicator("Active")
                .setContent(R.id.listViewActive));
        tabHost.addTab(tabHost.newTabSpec("completed")
                .setIndicator("Completed")
                .setContent(R.id.listViewCompleted));

        loadTasks();

        activeAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                activeTasks
        );
        listViewActive.setAdapter(activeAdapter);

        completedAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                completedTasks
        );
        listViewCompleted.setAdapter(completedAdapter);

        buttonAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = editTextTask.getText().toString().trim();
                if (text.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Write a task first", Toast.LENGTH_SHORT).show();
                } else {
                    // New tasks start as active and get a creation date.
                    Task newTask = new Task(text, System.currentTimeMillis(), false);
                    activeTasks.add(newTask);
                    activeAdapter.notifyDataSetChanged();
                    saveTasks();
                    editTextTask.setText("");
                }
            }
        });

        // Tap active task to mark as completed and move it.
        listViewActive.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                // Move the task to the completed list and persist the status change.
                Task completed = activeTasks.remove(position);
                completed.completed = true;
                completedTasks.add(completed);
                activeAdapter.notifyDataSetChanged();
                completedAdapter.notifyDataSetChanged();
                saveTasks();
                Toast.makeText(MainActivity.this, "Completed: " + completed.title + " (+1 reward)", Toast.LENGTH_SHORT).show();
            }
        });

        // Long-press active task to delete.
        listViewActive.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                Task removed = activeTasks.remove(position);
                activeAdapter.notifyDataSetChanged();
                saveTasks();
                Toast.makeText(MainActivity.this, "Deleted: " + removed.title, Toast.LENGTH_SHORT).show();
                return true;
            }
        });

        // Long-press completed task to delete.
        listViewCompleted.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                Task removed = completedTasks.remove(position);
                completedAdapter.notifyDataSetChanged();
                saveTasks();
                Toast.makeText(MainActivity.this, "Deleted: " + removed.title, Toast.LENGTH_SHORT).show();
                return true;
            }
        });
    }

    private void saveTasks() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // Store a single JSON array that includes both active and completed tasks.
        JSONArray jsonArray = new JSONArray();
        for (Task task : activeTasks) {
            jsonArray.put(task.toJson());
        }
        for (Task task : completedTasks) {
            jsonArray.put(task.toJson());
        }

        editor.putString(KEY_TASKS, jsonArray.toString());
        editor.apply();
    }

    private void loadTasks() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_TASKS, null);

        activeTasks.clear();
        completedTasks.clear();

        // Restore tasks and split them by their saved status.
        if (json != null) {
            try {
                JSONArray jsonArray = new JSONArray(json);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    Task task = Task.fromJson(obj);
                    if (task.completed) {
                        completedTasks.add(task);
                    } else {
                        activeTasks.add(task);
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    private static class Task {
        String title;
        long createdAt;
        boolean completed;

        Task(String title, long createdAt, boolean completed) {
            this.title = title;
            this.createdAt = createdAt;
            this.completed = completed;
        }

        String getStatusIcon() {
            return completed ? "✅" : "⭕";
        }

        String getFormattedDate() {
            return DATE_FORMAT.format(new Date(createdAt));
        }

        JSONObject toJson() {
            JSONObject object = new JSONObject();
            try {
                object.put("title", title);
                object.put("createdAt", createdAt);
                object.put("completed", completed);
            } catch (JSONException e) {
                e.printStackTrace();
            }
            return object;
        }

        static Task fromJson(JSONObject object) throws JSONException {
            String title = object.optString("title", "");
            long createdAt = object.optLong("createdAt", System.currentTimeMillis());
            boolean completed = object.optBoolean("completed", false);
            return new Task(title, createdAt, completed);
        }

        @Override
        public String toString() {
            return getStatusIcon() + " " + title + " (" + getFormattedDate() + ")";
        }
    }
}
