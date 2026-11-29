/*
 * Projet : Step Up
 * Fichier : DatabaseHelper.java
 * Description : Base de données SQLite locale pour persister comptes, profil corporel, séances et historique
 */
package com.emsi.stepup;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "stepup.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String TABLE_WORKOUTS = "workouts";
    private static final String TABLE_DAYS = "day_records";

    public static class UserProfile {
        public String email;
        public String name;
        public String password;
        public int age;
        public int heightCm;
        public int weightKg;
        public boolean isMale;
        public int activityLevel;
        public int goal;
        public boolean reminderEnabled;
        public String reminderTime;
    }

    public DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + "email TEXT PRIMARY KEY,"
                + "name TEXT NOT NULL,"
                + "password TEXT NOT NULL,"
                + "age INTEGER NOT NULL,"
                + "height_cm INTEGER NOT NULL,"
                + "weight_kg INTEGER NOT NULL,"
                + "is_male INTEGER NOT NULL,"
                + "activity_level INTEGER NOT NULL,"
                + "goal INTEGER NOT NULL,"
                + "reminder_enabled INTEGER NOT NULL,"
                + "reminder_time TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_WORKOUTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_email TEXT NOT NULL,"
                + "type INTEGER NOT NULL,"
                + "date TEXT NOT NULL,"
                + "duration_sec INTEGER NOT NULL,"
                + "steps INTEGER NOT NULL,"
                + "distance_km REAL NOT NULL,"
                + "calories INTEGER NOT NULL,"
                + "avg_speed_kmh REAL NOT NULL,"
                + "incline_percent REAL NOT NULL,"
                + "tracking_mode INTEGER NOT NULL,"
                + "route_serialized TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_DAYS + " ("
                + "user_email TEXT NOT NULL,"
                + "date TEXT NOT NULL,"
                + "day_name TEXT NOT NULL,"
                + "short_date TEXT NOT NULL,"
                + "steps INTEGER NOT NULL,"
                + "distance_km REAL NOT NULL,"
                + "calories INTEGER NOT NULL,"
                + "PRIMARY KEY (user_email, date))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_WORKOUTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DAYS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    public UserProfile getUser(String email) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, null, "LOWER(email)=LOWER(?)",
                new String[]{email}, null, null, null)) {
            if (c.moveToFirst()) {
                UserProfile u = new UserProfile();
                u.email = c.getString(c.getColumnIndexOrThrow("email"));
                u.name = c.getString(c.getColumnIndexOrThrow("name"));
                u.password = c.getString(c.getColumnIndexOrThrow("password"));
                u.age = c.getInt(c.getColumnIndexOrThrow("age"));
                u.heightCm = c.getInt(c.getColumnIndexOrThrow("height_cm"));
                u.weightKg = c.getInt(c.getColumnIndexOrThrow("weight_kg"));
                u.isMale = c.getInt(c.getColumnIndexOrThrow("is_male")) == 1;
                u.activityLevel = c.getInt(c.getColumnIndexOrThrow("activity_level"));
                u.goal = c.getInt(c.getColumnIndexOrThrow("goal"));
                u.reminderEnabled = c.getInt(c.getColumnIndexOrThrow("reminder_enabled")) == 1;
                u.reminderTime = c.getString(c.getColumnIndexOrThrow("reminder_time"));
                return u;
            }
        }
        return null;
    }

    public void upsertUser(UserProfile u) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", u.email);
        cv.put("name", u.name);
        cv.put("password", u.password);
        cv.put("age", u.age);
        cv.put("height_cm", u.heightCm);
        cv.put("weight_kg", u.weightKg);
        cv.put("is_male", u.isMale ? 1 : 0);
        cv.put("activity_level", u.activityLevel);
        cv.put("goal", u.goal);
        cv.put("reminder_enabled", u.reminderEnabled ? 1 : 0);
        cv.put("reminder_time", u.reminderTime);
        db.insertWithOnConflict(TABLE_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public long insertWorkout(String userEmail, Workout w) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("type", w.getType());
        cv.put("date", w.getDate());
        cv.put("duration_sec", w.getDurationSec());
        cv.put("steps", w.getSteps());
        cv.put("distance_km", w.getDistanceKm());
        cv.put("calories", w.getCalories());
        cv.put("avg_speed_kmh", w.getAvgSpeedKmh());
        cv.put("incline_percent", w.getInclinePercent());
        cv.put("tracking_mode", w.getTrackingMode());
        cv.put("route_serialized", w.getRouteSerialized());
        long id = db.insert(TABLE_WORKOUTS, null, cv);
        w.setId(id);
        return id;
    }

    public void deleteWorkout(long workoutId) {
        if (workoutId < 0) {
            return;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_WORKOUTS, "id=?", new String[]{String.valueOf(workoutId)});
    }

    public List<Workout> getWorkouts(String userEmail) {
        List<Workout> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_WORKOUTS, null, "LOWER(user_email)=LOWER(?)",
                new String[]{userEmail}, null, null, "id DESC")) {
            while (c.moveToNext()) {
                list.add(new Workout(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getInt(c.getColumnIndexOrThrow("type")),
                        c.getString(c.getColumnIndexOrThrow("date")),
                        c.getInt(c.getColumnIndexOrThrow("duration_sec")),
                        c.getInt(c.getColumnIndexOrThrow("steps")),
                        c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        c.getInt(c.getColumnIndexOrThrow("calories")),
                        c.getDouble(c.getColumnIndexOrThrow("avg_speed_kmh")),
                        c.getDouble(c.getColumnIndexOrThrow("incline_percent")),
                        c.getInt(c.getColumnIndexOrThrow("tracking_mode")),
                        c.getString(c.getColumnIndexOrThrow("route_serialized"))
                ));
            }
        }
        return list;
    }

    public void upsertDayRecord(String userEmail, DayRecord d) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("date", d.getDate());
        cv.put("day_name", d.getDayName());
        cv.put("short_date", d.getShortDate());
        cv.put("steps", d.getSteps());
        cv.put("distance_km", d.getDistanceKm());
        cv.put("calories", d.getCalories());
        db.insertWithOnConflict(TABLE_DAYS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public DayRecord getDayRecord(String userEmail, String date) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_DAYS, null, "LOWER(user_email)=LOWER(?) AND date=?",
                new String[]{userEmail, date}, null, null, null)) {
            if (c.moveToFirst()) {
                return new DayRecord(
                        c.getString(c.getColumnIndexOrThrow("date")),
                        c.getString(c.getColumnIndexOrThrow("day_name")),
                        c.getString(c.getColumnIndexOrThrow("short_date")),
                        c.getInt(c.getColumnIndexOrThrow("steps")),
                        c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        c.getInt(c.getColumnIndexOrThrow("calories"))
                );
            }
        }
        return null;
    }
}
