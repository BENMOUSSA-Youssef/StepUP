/*
 * Projet : Step Up
 * Fichier : WorkoutAdapter.java
 * Description : Adaptateur de liste de séances avec logos vectoriels par sport
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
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
            ImageView ivIcon = view.findViewById(R.id.ivItemIcon);

            int t = w.getType();
            String name = (t >= 0 && t < typeNames.length) ? typeNames[t] : typeNames[0];
            tvType.setText(name);
            tvDate.setText(w.getDate());
            if (t == FitnessCalculator.TYPE_TREADMILL) {
                String modeBrief = (w.getTrackingMode() == FitnessCalculator.MODE_TREADMILL_PHONE_ON_USER) ? "Sur soi" : "Posé";
                tvInfo.setText(String.format(java.util.Locale.getDefault(), "%.2f km • %d min • %d kcal • %.1f km/h (%s)",
                        w.getDistanceKm(), Math.max(1, w.getDurationSeconds() / 60),
                        w.getCalories(), w.getAvgSpeedKmh(), modeBrief));
            } else {
                tvInfo.setText(getContext().getString(R.string.item_info,
                        w.getDistanceKm(), Math.max(1, w.getDurationSeconds() / 60),
                        w.getCalories(), FitnessCalculator.formatPace(w.getAvgSpeedKmh())));
            }

            if (ivIcon != null) {
                if (t == FitnessCalculator.TYPE_RUN) {
                    ivIcon.setImageResource(R.drawable.ic_sport_run);
                    ivIcon.setColorFilter(Color.parseColor("#FF6B00"));
                } else if (t == FitnessCalculator.TYPE_BIKE) {
                    ivIcon.setImageResource(R.drawable.ic_sport_bike);
                    ivIcon.setColorFilter(Color.parseColor("#22D3EE"));
                } else if (t == FitnessCalculator.TYPE_TREADMILL) {
                    ivIcon.setImageResource(R.drawable.ic_sport_treadmill);
                    ivIcon.setColorFilter(Color.parseColor("#8B5CF6"));
                } else {
                    ivIcon.setImageResource(R.drawable.ic_sport_walk);
                    ivIcon.setColorFilter(Color.parseColor("#10B981"));
                }
            }
        }
        return view;
    }
}
