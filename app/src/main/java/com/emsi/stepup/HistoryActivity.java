/*
 * Projet : Step Up
 * Fichier : HistoryActivity.java
 * Description : Historique des journées et séances (ListView, PopupMenu, DatePickerDialog, AlertDialog)
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class HistoryActivity extends BaseActivity {

    private TextView tvDaySummary;
    private TextView tvDetail;
    private Button btnPickDate;
    private Button btnFilter;
    private ListView lvWorkouts;

    private final ArrayList<Workout> displayed = new ArrayList<>();
    private WorkoutAdapter adapter;

    private String selectedDate = null;  // dd/MM/yyyy ou null = toutes les dates
    private int selectedType = -1;       // -1 = tous les types

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        enableBack();

        tvDaySummary = findViewById(R.id.tvDaySummary);
        tvDetail = findViewById(R.id.tvDetail);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnFilter = findViewById(R.id.btnFilter);
        Button btnReset = findViewById(R.id.btnReset);
        lvWorkouts = findViewById(R.id.lvWorkouts);
        lvWorkouts.setEmptyView(findViewById(R.id.tvEmpty));

        // Date reçue par Intent (getStringExtra)
        String date = getIntent().getStringExtra(DataStore.EXTRA_DATE);
        showDaySummary(date != null ? date : DataStore.todayString());
        tvDetail.setText(R.string.detail_hint);

        // ListView + ArrayAdapter
        adapter = new WorkoutAdapter(this, displayed);
        lvWorkouts.setAdapter(adapter);
        refreshList();

        // Sélection d'un élément : affichage de ses informations
        lvWorkouts.setOnItemClickListener((parent, view, position, id) ->
                showDetail(adapter.getItem(position)));

        // Appui long : suppression après confirmation
        lvWorkouts.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(adapter.getItem(position));
            return true;
        });

        btnPickDate.setOnClickListener(v -> showDatePicker());
        btnFilter.setOnClickListener(v -> showFilterMenu());
        btnReset.setOnClickListener(v -> {
            selectedDate = null;
            selectedType = -1;
            btnPickDate.setText(R.string.btn_pick_date);
            btnFilter.setText(R.string.btn_filter);
            showDaySummary(DataStore.todayString());
            tvDetail.setText(R.string.detail_hint);
            refreshList();
        });
    }

    /** Recalcule la liste affichée selon les filtres puis actualise l'adaptateur. */
    private void refreshList() {
        ArrayList<Workout> filtered = new ArrayList<>();
        for (Workout w : DataStore.workouts) {
            boolean okType = selectedType == -1 || w.getType() == selectedType;
            boolean okDate = selectedDate == null || w.getDate().startsWith(selectedDate);
            if (okType && okDate) {
                filtered.add(w);
            }
        }
        adapter.clear();
        adapter.addAll(filtered);
        adapter.notifyDataSetChanged();
    }

    private void showDaySummary(String date) {
        for (DayRecord d : DataStore.days) {
            if (d.getDate().equals(date)) {
                tvDaySummary.setText(getString(R.string.day_summary_title, date) + "\n"
                        + getString(R.string.day_summary, d.getSteps(), d.getDistanceKm(), d.getCalories()));
                return;
            }
        }
        tvDaySummary.setText(getString(R.string.no_day_data, date));
    }

    private void showDetail(Workout w) {
        if (w == null) {
            return;
        }
        String typeName = getResources().getStringArray(R.array.workout_types)[w.getType()];
        tvDetail.setText(getString(R.string.detail_text, typeName, w.getDate(),
                DataStore.formatDuration(w.getDurationSec()), w.getSteps(),
                w.getDistanceKm(), w.getCalories()));
    }

    private void confirmDelete(Workout w) {
        if (w == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(R.string.confirm_delete_msg)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    DataStore.workouts.remove(w);
                    refreshList();
                    tvDetail.setText(R.string.detail_hint);
                    Toast.makeText(this, R.string.toast_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    /** DatePickerDialog : choisir une date pour filtrer les séances. */
    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            selectedDate = String.format(Locale.FRANCE, "%02d/%02d/%04d", day, month + 1, year);
            btnPickDate.setText(selectedDate);
            showDaySummary(selectedDate);
            refreshList();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    /** PopupMenu associé au bouton "Type". */
    private void showFilterMenu() {
        PopupMenu popup = new PopupMenu(this, btnFilter);
        popup.getMenuInflater().inflate(R.menu.menu_filter, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.filter_walk) {
                selectedType = 0;
            } else if (id == R.id.filter_run) {
                selectedType = 1;
            } else if (id == R.id.filter_bike) {
                selectedType = 2;
            } else {
                selectedType = -1;
            }
            btnFilter.setText(selectedType == -1 ? getString(R.string.btn_filter) : item.getTitle());
            refreshList();
            return true;
        });
        popup.show();
    }
}
