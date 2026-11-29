/*
 * Projet : Step Up
 * Fichier : WorkoutAdapter.java
 * Description : ArrayAdapter personnalisé affichant une séance par ligne dans la ListView
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

public class WorkoutAdapter extends ArrayAdapter<Workout> {

    private final String[] typeNames;

    public WorkoutAdapter(@NonNull Context context, @NonNull List<Workout> data) {
        super(context, 0, data);
        typeNames = context.getResources().getStringArray(R.array.workout_types);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(getContext()).inflate(R.layout.item_workout, parent, false);
        }

        Workout w = getItem(position);
        if (w != null) {
            TextView tvType = view.findViewById(R.id.tvItemType);
            TextView tvDate = view.findViewById(R.id.tvItemDate);
            TextView tvInfo = view.findViewById(R.id.tvItemInfo);

            String name = (w.getType() >= 0 && w.getType() < typeNames.length)
                    ? typeNames[w.getType()] : typeNames[0];
            tvType.setText(name);
            tvDate.setText(w.getDate());
            tvInfo.setText(getContext().getString(R.string.item_info,
                    w.getDistanceKm(), Math.max(1, w.getDurationSec() / 60),
                    w.getCalories(), FitnessCalculator.formatPace(w.getAvgSpeedKmh())));
        }
        return view;
    }
}
