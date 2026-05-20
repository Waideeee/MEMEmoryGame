package com.example.mememorygame;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class LevelsActivity extends AppCompatActivity {

    private RecyclerView rvLevels;
    private TextView tvTabEasy, tvTabMedium, tvTabHard;
    private TextView tvSelectedLevelTitle, tvBestTime, tvBestMoves;
    private ProgressBar pbCompletion;
    private TextView tvCompletionStats, tvCompletionPercent;

    private int currentDifficulty = 1; // 1: Easy, 2: Medium, 3: Hard
    private int selectedLevel = 1;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_levels);

        prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.levels_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        setDotPatternBackground();
        bindViews();
        setupTabs();
        setupGrid();
        updateProgress();
    }

    private void bindViews() {
        rvLevels = findViewById(R.id.rv_levels);
        tvTabEasy = findViewById(R.id.tab_easy);
        tvTabMedium = findViewById(R.id.tab_medium);
        tvTabHard = findViewById(R.id.tab_hard);
        tvSelectedLevelTitle = findViewById(R.id.tv_selected_level_title);
        tvBestTime = findViewById(R.id.tv_best_time);
        tvBestMoves = findViewById(R.id.tv_best_moves);
        pbCompletion = findViewById(R.id.pb_completion);
        tvCompletionStats = findViewById(R.id.tv_completion_stats);
        tvCompletionPercent = findViewById(R.id.tv_completion_percent);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_settings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btn_play_selected).setOnClickListener(v -> startLevel());
    }

    private void setupTabs() {
        View.OnClickListener tabListener = v -> {
            int id = v.getId();
            if (id == R.id.tab_easy) currentDifficulty = 1;
            else if (id == R.id.tab_medium) currentDifficulty = 2;
            else if (id == R.id.tab_hard) currentDifficulty = 3;
            updateTabUI();
            setupGrid();
        };

        tvTabEasy.setOnClickListener(tabListener);
        tvTabMedium.setOnClickListener(tabListener);
        tvTabHard.setOnClickListener(tabListener);
        updateTabUI();
    }

    private void updateTabUI() {
        tvTabEasy.setBackgroundResource(currentDifficulty == 1 ? R.drawable.tab_selected_bg : R.drawable.tab_unselected_bg);
        tvTabEasy.setTextColor(currentDifficulty == 1 ? Color.WHITE : Color.parseColor("#E91E63"));

        tvTabMedium.setBackgroundResource(currentDifficulty == 2 ? R.drawable.tab_selected_bg : R.drawable.tab_unselected_bg);
        tvTabMedium.setTextColor(currentDifficulty == 2 ? Color.WHITE : Color.parseColor("#E91E63"));

        tvTabHard.setBackgroundResource(currentDifficulty == 3 ? R.drawable.tab_selected_bg : R.drawable.tab_unselected_bg);
        tvTabHard.setTextColor(currentDifficulty == 3 ? Color.WHITE : Color.parseColor("#E91E63"));
    }

    private void setupGrid() {
        int levelCount = 25;
        List<LevelModel> levels = new ArrayList<>();
        int userLevel = prefs.getInt(MainActivity.KEY_LEVEL, 1);

        for (int i = 1; i <= levelCount; i++) {
            boolean unlocked = i <= userLevel;
            boolean completed = i < userLevel;
            levels.add(new LevelModel(i, unlocked, completed));
        }

        rvLevels.setLayoutManager(new GridLayoutManager(this, 5));
        rvLevels.setAdapter(new LevelsAdapter(levels));
        
        updateSelectedLevelInfo(selectedLevel);
    }

    private void updateSelectedLevelInfo(int level) {
        String diffName = currentDifficulty == 3 ? "Hard" : currentDifficulty == 2 ? "Medium" : "Easy";
        tvSelectedLevelTitle.setText("Level " + level + " — " + diffName);
        // Placeholders for actual stats
        tvBestTime.setText("🕒 --:--");
        tvBestMoves.setText("🎯 -- Moves");
    }

    private void updateProgress() {
        int userLevel = prefs.getInt(MainActivity.KEY_LEVEL, 1);
        int total = 25;
        int completed = userLevel - 1;
        int percent = (completed * 100) / total;

        tvCompletionStats.setText(completed + " / " + total + " Levels Complete");
        tvCompletionPercent.setText(percent + "%");
        pbCompletion.setProgress(percent);
    }

    private void startLevel() {
        int cols = currentDifficulty == 3 ? 8 : currentDifficulty == 2 ? 6 : 4;
        int pairs = currentDifficulty == 3 ? 32 : currentDifficulty == 2 ? 18 : 8;
        String diffName = currentDifficulty == 3 ? "Hard" : currentDifficulty == 2 ? "Medium" : "Easy";

        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_FRESH, true);
        intent.putExtra(GameActivity.EXTRA_GRID_COLS, cols);
        intent.putExtra(GameActivity.EXTRA_NUM_PAIRS, pairs);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, diffName);
        startActivity(intent);
    }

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
        findViewById(R.id.levels_root).setBackground(bg);
    }

    // ── Adapter and ViewHolders ────────────────────────────────────────────────

    private class LevelsAdapter extends RecyclerView.Adapter<LevelViewHolder> {
        private final List<LevelModel> list;
        LevelsAdapter(List<LevelModel> list) { this.list = list; }

        @NonNull @Override
        public LevelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new LevelViewHolder(LayoutInflater.from(LevelsActivity.this)
                    .inflate(R.layout.item_level_circle, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull LevelViewHolder holder, int position) {
            LevelModel m = list.get(position);
            holder.tvNum.setText(String.valueOf(m.number));
            holder.ivLock.setVisibility(m.unlocked ? View.GONE : View.VISIBLE);
            holder.tvNum.setVisibility(m.unlocked ? View.VISIBLE : View.GONE);
            holder.ivStar.setVisibility(m.completed ? View.VISIBLE : View.GONE);

            if (m.number == selectedLevel) {
                holder.circle.setBackgroundResource(R.drawable.level_circle_selected_bg);
            } else {
                holder.circle.setBackgroundResource(m.unlocked ? R.drawable.level_circle_bg : R.drawable.level_circle_locked_bg);
            }

            holder.itemView.setOnClickListener(v -> {
                if (m.unlocked) {
                    selectedLevel = m.number;
                    notifyDataSetChanged();
                    updateSelectedLevelInfo(selectedLevel);
                }
            });
        }
        @Override public int getItemCount() { return list.size(); }
    }

    private static class LevelViewHolder extends RecyclerView.ViewHolder {
        TextView tvNum; View circle; ImageView ivLock, ivStar;
        LevelViewHolder(View v) {
            super(v);
            tvNum = v.findViewById(R.id.tv_level_number);
            circle = v.findViewById(R.id.fl_level_circle);
            ivLock = v.findViewById(R.id.iv_lock);
            ivStar = v.findViewById(R.id.iv_level_star);
        }
    }

    private static class LevelModel {
        int number; boolean unlocked, completed;
        LevelModel(int n, boolean u, boolean c) { number = n; unlocked = u; completed = c; }
    }
}
