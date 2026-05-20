package com.example.mememorygame;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

public class MainActivity extends AppCompatActivity {

    static final String PREFS = "memegame_prefs";
    static final String KEY_LEVEL = "level";
    static final String KEY_MEMES_FOUND = "memes_found";
    static final String KEY_GAME_IN_PROGRESS = "game_in_progress";
    static final String KEY_SOUND = "sound_enabled";
    static final String KEY_MUSIC = "music_enabled";
    static final String KEY_AUTOSAVE = "pref_autosave";

    private TextView tvLevel, tvMemesFound;
    private MediaPlayer homeMusic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int paddingSide = (int) (24 * getResources().getDisplayMetrics().density);
            v.setPadding(paddingSide + bars.left, bars.top, paddingSide + bars.right, bars.bottom);
            return insets;
        });

        setDotPatternBackground();

        tvLevel = findViewById(R.id.tv_level);
        tvMemesFound = findViewById(R.id.tv_memes_found);

        findViewById(R.id.btn_play).setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            if (hasSavedGame(prefs)) {
                int savedDiff = prefs.getInt("saved_difficulty", 1);
                Intent intent = new Intent(this, GameActivity.class);
                intent.putExtra(GameActivity.EXTRA_DIFFICULTY, savedDiff == 3 ? "Hard" : savedDiff == 2 ? "Medium" : "Easy");
                intent.putExtra("resume", true);
                startActivity(intent);
            } else {
                openDifficultyScreen();
            }
        });
        findViewById(R.id.btn_levels).setOnClickListener(v -> {
            startActivity(new Intent(this, LevelsActivity.class));
        });
        findViewById(R.id.btn_settings).setOnClickListener(v -> openSettings());

        setupWobbleAnimations();
    }

    private void setupWobbleAnimations() {
        ImageView leftIcon = findViewById(R.id.iv_title_icon_left);
        ImageView rightIcon = findViewById(R.id.iv_title_icon_right);

        ObjectAnimator leftWobble = ObjectAnimator.ofFloat(
                leftIcon, "rotation", -15f, -23f, -15f, -7f, -15f);
        leftWobble.setDuration(2000);
        leftWobble.setRepeatCount(ValueAnimator.INFINITE);
        leftWobble.setInterpolator(new AccelerateDecelerateInterpolator());
        leftWobble.start();

        ObjectAnimator rightWobble = ObjectAnimator.ofFloat(
                rightIcon, "rotation", 15f, 23f, 15f, 7f, 15f);
        rightWobble.setDuration(2400);
        rightWobble.setRepeatCount(ValueAnimator.INFINITE);
        rightWobble.setInterpolator(new AccelerateDecelerateInterpolator());
        rightWobble.start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUI();
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        updatePlayButton(prefs);
        if (prefs.getBoolean(KEY_MUSIC, true)) {
            startHomeMusic();
        }
        LocalBroadcastManager.getInstance(this)
                .registerReceiver(musicToggleReceiver, new IntentFilter("ACTION_MUSIC_TOGGLE"));
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopHomeMusic();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(musicToggleReceiver);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releaseHomeMusic();
    }

    // ── Home music ─────────────────────────────────────────────────────────────

    private final BroadcastReceiver musicToggleReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean on = intent.getBooleanExtra("music_on", true);
            if (on) startHomeMusic();
            else stopHomeMusic();
        }
    };

    public void startHomeMusic() {
        if (homeMusic == null) {
            homeMusic = MediaPlayer.create(this, R.raw.home_music);
            if (homeMusic != null) {
                homeMusic.setLooping(true);
                homeMusic.setVolume(0.6f, 0.6f);
            }
        }
        if (homeMusic != null && !homeMusic.isPlaying()) {
            homeMusic.start();
        }
    }

    public void stopHomeMusic() {
        if (homeMusic != null && homeMusic.isPlaying()) {
            homeMusic.pause();
        }
    }

    private void releaseHomeMusic() {
        if (homeMusic != null) {
            if (homeMusic.isPlaying()) homeMusic.stop();
            homeMusic.release();
            homeMusic = null;
        }
    }

    private void refreshUI() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int level = prefs.getInt(KEY_LEVEL, 1);
        int memesFound = prefs.getInt(KEY_MEMES_FOUND, 0);

        tvLevel.setText(getString(R.string.level_format, level));
        tvMemesFound.setText(getString(R.string.memes_found_format, memesFound));
    }

    private boolean hasSavedGame(SharedPreferences prefs) {
        return prefs.getBoolean(KEY_AUTOSAVE, false)
                && prefs.contains("saved_cards");
    }

    private void updatePlayButton(SharedPreferences prefs) {
        android.widget.Button btnPlay = findViewById(R.id.btn_play);
        if (hasSavedGame(prefs)) {
            btnPlay.setText("▶  Continue");
            btnPlay.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#1A8860")));
        } else {
            btnPlay.setText("▶  Play");
            btnPlay.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#6A1B9A")));
        }
    }

    // ── Dot pattern background ─────────────────────────────────────────────────

    private void setDotPatternBackground() {
        float density = getResources().getDisplayMetrics().density;
        int spacing = Math.round(20 * density);
        int dotRadius = Math.max(1, Math.round(1.5f * density));

        Bitmap tile = Bitmap.createBitmap(spacing, spacing, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(tile);
        canvas.drawColor(Color.WHITE);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#D4DCE6"));
        canvas.drawCircle(spacing / 2f, spacing / 2f, dotRadius, paint);

        BitmapDrawable bg = new BitmapDrawable(getResources(), tile);
        bg.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        findViewById(R.id.main).setBackground(bg);
    }

    // ── Actions ────────────────────────────────────────────────────────────────

    private void openDifficultyScreen() {
        startActivity(new Intent(this, DifficultyActivity.class));
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void launchFreshGame() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int level = prefs.getInt(KEY_LEVEL, 1);

        int cols = 4;
        int pairs = 8;
        String diff = "Easy";

        if (level >= 3) {
            cols = 8; pairs = 32; diff = "Hard";
        } else if (level >= 2) {
            cols = 6; pairs = 18; diff = "Medium";
        }

        prefs.edit().putBoolean(KEY_GAME_IN_PROGRESS, true).apply();

        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_FRESH, true);
        intent.putExtra(GameActivity.EXTRA_GRID_COLS, cols);
        intent.putExtra(GameActivity.EXTRA_NUM_PAIRS, pairs);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, diff);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    private void showLevels() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int level = prefs.getInt(KEY_LEVEL, 1);
        int memesFound = prefs.getInt(KEY_MEMES_FOUND, 0);
        boolean gameInProgress = prefs.getBoolean(KEY_GAME_IN_PROGRESS, false);

        StringBuilder sb = new StringBuilder();
        sb.append("Current Level: ").append(level).append("\n");
        sb.append("Total Memes Found: ").append(memesFound).append("\n\n");

        int completedGames = (memesFound / 8);
        sb.append("Games Completed: ").append(completedGames).append("\n");

        if (gameInProgress) {
            sb.append("\nYou have a game in progress!");
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Levels")
                .setMessage(sb.toString())
                .setPositiveButton("Play Level " + level, (d, w) -> launchFreshGame());

        if (gameInProgress) {
            builder.setNeutralButton("Continue Game", (d, w) -> {
                Intent intent = new Intent(this, GameActivity.class);
                intent.putExtra(GameActivity.EXTRA_FRESH, false);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
            });
        }

        builder.setNegativeButton("Close", null).show();
    }
}
