package com.gamebazar.topup.db;

import android.content.Context;
import android.content.SharedPreferences;

import com.gamebazar.topup.utilities.common.Constants;


public class PreferenceManager {
    private final SharedPreferences sharedPreferences;

    public PreferenceManager(Context context) {
        if (context != null) {
            sharedPreferences = context.getApplicationContext()
                    .getSharedPreferences(Constants.KEY_DB_NAME, Context.MODE_PRIVATE);
        } else {
            throw new IllegalArgumentException("Context cannot be null");
        }
    }

    public void putString(String key, String value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(key, value);
        editor.apply();
    }

    public String getString(String key) {
        String value = sharedPreferences.getString(key, null);
        return value;
    }

    public void putInt(String key, int value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(key, value);
        editor.apply();
    }

    public int getInt(String key) {
        return sharedPreferences.getInt(key, 0);
    }

    public void putBoolean(String key, boolean value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    public boolean getBoolean(String key) {
        return sharedPreferences.getBoolean(key, false);
    }

    public void clearDB() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.apply();
    }
}

