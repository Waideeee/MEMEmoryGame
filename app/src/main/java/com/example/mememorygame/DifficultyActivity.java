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
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.card.MaterialCardView;

public class DifficultyActivity extends AppCompatActivity {

    private static final String[] NAMES  = {"Easy", "Medium", "Hard"};
    private static final String[] EMOJIS = {"🟢", "🔥", "💀"};
    private static final String[] INFOS  = {
        "4×4 Grid · 8 Pairs",
        "6×6 Grid · 18 Pairs",
        "8×8 Grid · 32 Pairs"
    };
    private static final int[] GRID_COLS = {4, 6, 8};
    private static final int[] NUM_PAIRS  = {8, 18, 32};

    private int selectedIndex = 0;
    private final MaterialCardView[] cardViews = new MaterialCardView[3];
    private final ImageView[]        radioViews = new ImageView[3];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_difficulty);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.diff_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        setDotPatternBackground();

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_settings_difficulty).setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
        });
        findViewById(R.id.btn_start_game).setOnClickListener(v -> startSelectedGame());

        buildCards();
        updateSelection();
    }

    // ── Build difficulty cards ─────────────────────────────────────────────────

    private void buildCards() {
        LinearLayout container = findViewById(R.id.ll_difficulties);

        for (int i = 0; i < 3; i++) {
            final int index = i;
            View item = getLayoutInflater().inflate(R.layout.item_difficulty, container, false);

            ((TextView) item.findViewById(R.id.tv_emoji)).setText(EMOJIS[i]);
            ((TextView) item.findViewById(R.id.tv_difficulty_name)).setText(NAMES[i]);
            ((TextView) item.findViewById(R.id.tv_difficulty_info)).setText(INFOS[i]);

            cardViews[i]  = (MaterialCardView) item;
            radioViews[i] = item.findViewById(R.id.iv_radio);

            item.setOnClickListener(v -> {
                selectedIndex = index;
                updateSelection();
            });

            container.addView(item);
        }
    }

    private void updateSelection() {
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == selectedIndex);
            cardViews[i].setStrokeColor(sel ? Color.parseColor("#1E889E") : Color.parseColor("#E0E0E0"));
            cardViews[i].setCardBackgroundColor(sel ? Color.parseColor("#EFF9FB") : Color.WHITE);
            radioViews[i].setImageResource(sel ? R.drawable.ic_radio_on : R.drawable.ic_radio_off);
        }
    }

    // ── Start game ─────────────────────────────────────────────────────────────

    private void startSelectedGame() {
        getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
                .edit().putBoolean(MainActivity.KEY_GAME_IN_PROGRESS, true).apply();

        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_FRESH,     true);
        intent.putExtra(GameActivity.EXTRA_GRID_COLS,  GRID_COLS[selectedIndex]);
        intent.putExtra(GameActivity.EXTRA_NUM_PAIRS,  NUM_PAIRS[selectedIndex]);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, NAMES[selectedIndex]);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    // ── Dot pattern (same as MainActivity) ────────────────────────────────────

    private void setDotPatternBackground() {
        float density = getResources().getDisplayMetrics().density;
        int spacing   = Math.round(20 * density);
        int dotRadius = Math.max(1, Math.round(1.5f * density));

        Bitmap tile = Bitmap.createBitmap(spacing, spacing, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(tile);
        canvas.drawColor(Color.WHITE);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#D4DCE6"));
        canvas.drawCircle(spacing / 2f, spacing / 2f, dotRadius, paint);

        BitmapDrawable bg = new BitmapDrawable(getResources(), tile);
        bg.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        findViewById(R.id.diff_root).setBackground(bg);
    }

}
