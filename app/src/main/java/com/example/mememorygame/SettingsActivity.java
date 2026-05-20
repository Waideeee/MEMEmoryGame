package com.example.mememorygame;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsActivity extends AppCompatActivity {

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);

        MaterialSwitch swSound = findViewById(R.id.sw_sound_effects);
        MaterialSwitch swMusic = findViewById(R.id.sw_music);
        MaterialSwitch swAutosave = findViewById(R.id.sw_autosave);

        swSound.setChecked(prefs.getBoolean(MainActivity.KEY_SOUND, true));
        swMusic.setChecked(prefs.getBoolean(MainActivity.KEY_MUSIC, true));
        swAutosave.setChecked(prefs.getBoolean(MainActivity.KEY_AUTOSAVE, false));

        swSound.setOnCheckedChangeListener((v, isChecked) -> {
            prefs.edit().putBoolean(MainActivity.KEY_SOUND, isChecked).apply();
        });

        swMusic.setOnCheckedChangeListener((v, isChecked) -> {
            prefs.edit().putBoolean(MainActivity.KEY_MUSIC, isChecked).apply();
            Intent intent = new Intent("ACTION_MUSIC_TOGGLE");
            intent.putExtra("music_on", isChecked);
            LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
        });

        swAutosave.setOnCheckedChangeListener((v, isChecked) -> {
            prefs.edit().putBoolean(MainActivity.KEY_AUTOSAVE, isChecked).apply();
            if (!isChecked) {
                prefs.edit()
                        .remove("saved_cards")
                        .remove("saved_moves")
                        .remove("saved_time")
                        .remove("saved_difficulty")
                        .remove("saved_hints")
                        .apply();
            }
        });

        findViewById(R.id.btn_settings_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_close_settings).setOnClickListener(v -> finish());
        findViewById(R.id.btn_reset).setOnClickListener(v -> showResetConfirmation());
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }

    private void showResetConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Reset Progress?")
                .setMessage("Are you sure you want to clear all your progress? This cannot be undone.")
                .setPositiveButton("Reset", (d, w) -> {
                    prefs.edit().clear().apply();
                    Toast.makeText(this, "Progress reset!", Toast.LENGTH_SHORT).show();
                    // Optional: recreate main activity if needed, but simple clear is requested
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
