package com.example.mememorygame;

import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GameActivity extends AppCompatActivity {

    static final String EXTRA_FRESH      = "fresh_game";
    static final String EXTRA_GRID_COLS  = "grid_cols";
    static final String EXTRA_NUM_PAIRS  = "num_pairs";
    static final String EXTRA_DIFFICULTY = "difficulty";

    // ── Card images (28 unique faces) ─────────────────────────────────────────
    private static final int[] CARD_IMAGES = {
        R.drawable.card_bimby,      R.drawable.card_carl,
        R.drawable.card_choa,       R.drawable.card_choaagain,
        R.drawable.card_choaulit,   R.drawable.card_cj,
        R.drawable.card_cjnanaman,  R.drawable.card_dino,
        R.drawable.card_hahajoms,   R.drawable.card_hahahachoa,
        R.drawable.card_jomari,     R.drawable.card_joms,
        R.drawable.card_jomsnanaman,R.drawable.card_kolit,
        R.drawable.card_lars,       R.drawable.card_nica,
        R.drawable.card_shays,      R.drawable.card_xy,
        R.drawable.card_matt,       R.drawable.card_evert,
        R.drawable.card_klint,      R.drawable.card_train,
        R.drawable.card_santos,     R.drawable.card_sereys,
        R.drawable.card_johncarl,   R.drawable.card_nicanics,
        R.drawable.card_sleepingjoms,R.drawable.card_jomswme
    };

    // ── Matched meme reveals (index-matched 1-to-1 with CARD_IMAGES) ──────────
    private static final int[] REVEAL_IMAGES = {
        R.drawable.meme_bimby,      R.drawable.meme_carl,
        R.drawable.meme_choa,       R.drawable.meme_choaagain,
        R.drawable.meme_choaulit,   R.drawable.meme_cj,
        R.drawable.meme_cjnanaman,  R.drawable.meme_dino,
        R.drawable.meme_hahajoms,   R.drawable.meme_hahahachoa,
        R.drawable.meme_jomari,     R.drawable.meme_joms,
        R.drawable.meme_jomsnanaman,R.drawable.meme_kolit,
        R.drawable.meme_lars,       R.drawable.meme_nica,
        R.drawable.meme_shays,      R.drawable.meme_xy,
        R.drawable.meme_matt,       R.drawable.meme_evert,
        R.drawable.meme_klint,      R.drawable.meme_train,
        R.drawable.meme_santos,     R.drawable.meme_sereys,
        R.drawable.meme_johncarl,   R.drawable.meme_nicanics,
        R.drawable.meme_sleepingjoms,R.drawable.meme_jomswme
    };

    // ── Wrong-match reaction memes (shown during flashbang) ───────────────────
    private static final int[] WRONG_IMAGES = {
        R.drawable.mistake01, R.drawable.mistake02, R.drawable.mistake03,
        R.drawable.mistake04, R.drawable.mistake05, R.drawable.mistake06
    };

    // ── Wrong-match sound effects (played randomly during flashbang) ──────────
    private static final int[] WRONG_SOUNDS = {
        R.raw.faaah,   R.raw.ahhhh,         R.raw.taco_bell,
        R.raw.roblox_oof, R.raw.echo_fart,  R.raw.omg_bruh,
        R.raw.spongebob_disappointed
    };

    private static final int FLIP_DURATION   = 150;
    private static final int FLIP_CHECK_DELAY = 320;

    // ── Difficulty config ─────────────────────────────────────────────────────
    private int gridCols      = 4;
    private int numPairs      = 8;
    private int currentDifficulty = 1;
    private String difficultyName = "Easy";

    // ── Game state ────────────────────────────────────────────────────────────
    private List<MemoryCard> cards;
    private FrameLayout[] cardViews;
    private List<Integer> flippedCards = new ArrayList<>();
    private boolean canFlip = true;
    private int matchCount  = 0;
    private int moveCount   = 0;
    private int hintsRemaining = 5;
    private long elapsedSeconds = 0;
    private long timerBaseMs = 0; // Wall clock base for timer

    // ── Views ─────────────────────────────────────────────────────────────────
    private GridLayout gridCards;
    private TextView  tvMatches, tvMoves, tvHintCount, tvTimer;
    private View      matchOverlay;
    private ImageView ivCenterReveal;
    private View      flashbangOverlay;
    private ImageView ivFlashbangReaction;
    private FloatingActionButton btnHint;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;
    private final Random  rng     = new Random();

    private SharedPreferences prefs;

    // ── Music / sound ─────────────────────────────────────────────────────────
    private MediaPlayer mediaPlayer; // looping game music
    private MediaPlayer sfxPlayer;   // one-shot SFX (auto-released)

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        bindViews();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showQuitDialog();
            }
        });

        prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);

        boolean freshRequested = getIntent().getBooleanExtra(EXTRA_FRESH, false);

        if (savedInstanceState != null && savedInstanceState.containsKey("mid_card_order")) {
            // Priority 1: Restore from rotation/bundle
            restoreFromBundle(savedInstanceState);
        } else if (!freshRequested && prefs.getBoolean("mid_game_active", false)) {
            // Priority 2: Restore from kill/prefs
            restoreFromPrefs();
        } else {
            // Priority 3: Fresh game
            readDifficultyFromIntent(getIntent());
            initFreshGame();
        }
    }

    private void bindViews() {
        gridCards           = findViewById(R.id.grid_cards);
        tvMatches           = findViewById(R.id.tv_matches);
        tvMoves             = findViewById(R.id.tv_moves);
        tvHintCount         = findViewById(R.id.tv_hint_count);
        tvTimer             = findViewById(R.id.tv_timer);
        matchOverlay        = findViewById(R.id.match_overlay);
        ivCenterReveal      = findViewById(R.id.iv_center_reveal);
        flashbangOverlay    = findViewById(R.id.flashbang_overlay);
        ivFlashbangReaction = findViewById(R.id.iv_flashbang_reaction);
        btnHint             = findViewById(R.id.btn_hint);

        findViewById(R.id.btn_home).setOnClickListener(v -> showQuitDialog());
        findViewById(R.id.btn_restart).setOnClickListener(v -> initFreshGame());
        btnHint.setOnClickListener(v -> useHint());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra(EXTRA_FRESH, false)) {
            readDifficultyFromIntent(intent);
            initFreshGame();
        }
    }

    private void readDifficultyFromIntent(Intent intent) {
        gridCols       = intent.getIntExtra(EXTRA_GRID_COLS, 4);
        numPairs       = intent.getIntExtra(EXTRA_NUM_PAIRS, 8);
        difficultyName = intent.getStringExtra(EXTRA_DIFFICULTY);
        if (difficultyName == null) difficultyName = "Easy";
        currentDifficulty = numPairs == 32 ? 3 : numPairs == 18 ? 2 : 1;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cards != null && !cards.isEmpty() && !isGameWon()) {
            if (prefs.getBoolean(MainActivity.KEY_MUSIC, true)) {
                startMusic();
            }
            startTimer();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopTimer();
        pauseMusic();
        dismissFlashbang();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (cards != null && !isGameWon()) saveProgressNow();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        releaseMusic();
        releaseSfx();
    }

    // ── Game init ──────────────────────────────────────────────────────────────

    private void initFreshGame() {
        // Clear old mid-game state immediately
        prefs.edit()
                .putBoolean("mid_game_active", false)
                .remove("mid_card_order")
                .remove("mid_matched")
                .remove("mid_moves")
                .remove("mid_time")
                .remove("mid_hints")
                .apply();

        matchCount = 0;
        moveCount  = 0;
        elapsedSeconds = 0;
        hintsRemaining = 5;
        flippedCards.clear();
        canFlip = true;
        handler.removeCallbacksAndMessages(null);
        dismissFlashbang();

        // Build pairs
        List<Integer> resourceIds = new ArrayList<>();
        for (int i = 0; i < numPairs; i++) {
            int img = CARD_IMAGES[i % CARD_IMAGES.length];
            resourceIds.add(img);
            resourceIds.add(img);
        }
        Collections.shuffle(resourceIds);

        cards = new ArrayList<>();
        for (int resId : resourceIds) {
            cards.add(new MemoryCard(resId));
        }

        updateStats();
        updateHintBadge();
        setupGridFromCards(gridCols);

        startTimer();
    }

    private void setupGridFromCards(int cols) {
        gridCards.removeAllViews();
        gridCards.setColumnCount(cols);

        TextView diffLabel = findViewById(R.id.tv_difficulty_label);
        diffLabel.setText(difficultyName);

        int totalCards = cards.size();
        cardViews = new FrameLayout[totalCards];

        for (int i = 0; i < totalCards; i++) {
            gridCards.addView(createCardView(i));
        }

        // Dummy cards for uneven grids
        int totalSlots = (int)(Math.ceil((double)totalCards / cols) * cols);
        if (totalSlots > totalCards) {
            // Need card size for dummies
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            float density   = getResources().getDisplayMetrics().density;
            int margin      = (int)((cols <= 4 ? 4 : cols <= 6 ? 3 : 2) * density);
            int cardSize    = (screenWidth - (int)(16 * density) - margin * cols * 2) / cols;

            for (int k = totalCards; k < totalSlots; k++) {
                View dummy = new View(this);
                GridLayout.LayoutParams p = new GridLayout.LayoutParams();
                p.width  = cardSize;
                p.height = cardSize;
                p.setMargins(margin, margin, margin, margin);
                dummy.setLayoutParams(p);
                gridCards.addView(dummy);
            }
        }
    }

    // ── Click handling ─────────────────────────────────────────────────────────

    private void onCardClicked(int index) {
        MemoryCard card = cards.get(index);
        if (!canFlip || card.isFaceUp() || card.isMatched()) return;

        playCardTap();
        card.setFaceUp(true);
        flipToFront(index);
        flippedCards.add(index);

        if (flippedCards.size() == 2) {
            canFlip = false;
            moveCount++;
            saveProgressNow(); // Save move count immediately
            updateStats();

            final int firstIdx = flippedCards.get(0);
            final int secondIdx = flippedCards.get(1);

            handler.postDelayed(() -> {
                if (cards.get(firstIdx).getImageRes() == cards.get(secondIdx).getImageRes()) {
                    // ── MATCH ────────────────────────────────────────────────
                    cards.get(firstIdx).setMatched(true);
                    cards.get(secondIdx).setMatched(true);
                    matchCount++;
                    saveProgressNow(); // Save match state immediately before animations

                    highlightMatchedCard(firstIdx);
                    highlightMatchedCard(secondIdx);
                    showCenterMatchReveal(cards.get(firstIdx).getImageRes());
                    updateStats();

                    canFlip = true;
                    if (matchCount == numPairs) {
                        handler.postDelayed(this::onGameWon, 1600);
                    }
                } else {
                    // ── MISMATCH ─────────────────────────────────────────────
                    playFlashbang();
                    handler.postDelayed(() -> {
                        flipToBack(firstIdx);
                        flipToBack(secondIdx);
                        cards.get(firstIdx).setFaceUp(false);
                        cards.get(secondIdx).setFaceUp(false);
                        canFlip = true;
                    }, 400);
                }
                flippedCards.clear();
            }, FLIP_CHECK_DELAY);
        }
    }

    // ── Flip animations ────────────────────────────────────────────────────────

    private void flipToFront(int index) {
        FrameLayout card = cardViews[index];
        View back  = card.findViewById(R.id.card_back_container);
        View front = card.findViewById(R.id.card_front_container);

        ObjectAnimator out = ObjectAnimator.ofFloat(card, "rotationY", 0f, 90f);
        out.setDuration(FLIP_DURATION);
        out.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) {
                back.setVisibility(View.GONE);
                front.setVisibility(View.VISIBLE);
                card.setRotationY(-90f);
                ObjectAnimator in = ObjectAnimator.ofFloat(card, "rotationY", -90f, 0f);
                in.setDuration(FLIP_DURATION);
                in.start();
            }
        });
        out.start();
    }

    private void flipToBack(int index) {
        FrameLayout card = cardViews[index];
        View back  = card.findViewById(R.id.card_back_container);
        View front = card.findViewById(R.id.card_front_container);

        ObjectAnimator out = ObjectAnimator.ofFloat(card, "rotationY", 0f, 90f);
        out.setDuration(FLIP_DURATION);
        out.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) {
                front.setVisibility(View.GONE);
                back.setVisibility(View.VISIBLE);
                card.setRotationY(-90f);
                ObjectAnimator in = ObjectAnimator.ofFloat(card, "rotationY", -90f, 0f);
                in.setDuration(FLIP_DURATION);
                in.start();
            }
        });
        out.start();
    }

    private void highlightMatchedCard(int index) {
        FrameLayout card = cardViews[index];
        card.setAlpha(0.85f);
        card.findViewById(R.id.card_front_container)
                .setBackgroundResource(R.drawable.card_matched_bg);
    }

    private void showCenterMatchReveal(int cardResId) {
        int memeResId = getRevealImage(cardResId);
        ivCenterReveal.setImageResource(cardResId);
        ivCenterReveal.setAlpha(0f);
        ivCenterReveal.setScaleX(0.7f);
        ivCenterReveal.setScaleY(0.7f);
        matchOverlay.setAlpha(1f);
        matchOverlay.setVisibility(View.VISIBLE);

        ivCenterReveal.animate()
            .alpha(1f).scaleX(1f).scaleY(1f).setDuration(150)
            .withEndAction(() ->
                handler.postDelayed(() ->
                    ivCenterReveal.animate().alpha(0f).setDuration(150)
                        .withEndAction(() -> {
                            ivCenterReveal.setImageResource(memeResId);
                            ivCenterReveal.animate().alpha(1f).setDuration(150)
                                .withEndAction(() ->
                                    handler.postDelayed(() ->
                                        matchOverlay.animate().alpha(0f).setDuration(200)
                                            .withEndAction(() -> matchOverlay.setVisibility(View.GONE))
                                            .start()
                                    , 600))
                                .start();
                        }).start()
                , 400))
            .start();
    }

    // ── Flashbang (wrong match) ────────────────────────────────────────────────

    private void playFlashbang() {
        int reactionImg  = WRONG_IMAGES[rng.nextInt(WRONG_IMAGES.length)];
        int soundRes     = WRONG_SOUNDS[rng.nextInt(WRONG_SOUNDS.length)];

        ivFlashbangReaction.setImageResource(reactionImg);
        ivFlashbangReaction.setAlpha(0f);
        flashbangOverlay.setAlpha(1f);
        flashbangOverlay.setVisibility(View.VISIBLE);

        handler.postDelayed(() ->
            ivFlashbangReaction.animate().alpha(1f).setDuration(200).start()
        , 100);

        releaseSfx();
        try {
            if (prefs.getBoolean(MainActivity.KEY_SOUND, true)) {
                sfxPlayer = MediaPlayer.create(this, soundRes);
                if (sfxPlayer != null) {
                    sfxPlayer.setOnCompletionListener(mp -> {
                        dismissFlashbang();
                        mp.release();
                        sfxPlayer = null;
                    });
                    sfxPlayer.start();
                    handler.postAtTime(() -> {
                        if (sfxPlayer != null) { try { sfxPlayer.stop(); } catch(Exception e){} sfxPlayer.release(); sfxPlayer = null; }
                        dismissFlashbang();
                    }, sfxPlayer, android.os.SystemClock.uptimeMillis() + 3000);
                } else {
                    handler.postDelayed(this::dismissFlashbang, 1200);
                }
            } else {
                handler.postDelayed(this::dismissFlashbang, 1200);
            }
        } catch (Exception e) {
            handler.postDelayed(this::dismissFlashbang, 1200);
        }
    }

    private void dismissFlashbang() {
        if (flashbangOverlay.getVisibility() != View.VISIBLE) return;
        flashbangOverlay.animate().alpha(0f).setDuration(250)
            .withEndAction(() -> {
                flashbangOverlay.setVisibility(View.GONE);
                ivFlashbangReaction.setAlpha(0f);
            }).start();
    }

    // ── Hint logic ─────────────────────────────────────────────────────────────

    private void useHint() {
        if (hintsRemaining <= 0) {
            Toast.makeText(this, "No hints left!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!canFlip) return;

        List<Integer> unmatchedIndices = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            if (!cards.get(i).isMatched() && !cards.get(i).isFaceUp()) {
                unmatchedIndices.add(i);
            }
        }
        if (unmatchedIndices.size() < 2) return;

        int hintIdx1 = -1, hintIdx2 = -1;
        outer:
        for (int i = 0; i < unmatchedIndices.size(); i++) {
            for (int j = i + 1; j < unmatchedIndices.size(); j++) {
                int a = unmatchedIndices.get(i);
                int b = unmatchedIndices.get(j);
                if (cards.get(a).getImageRes() == cards.get(b).getImageRes()) {
                    hintIdx1 = a; hintIdx2 = b; break outer;
                }
            }
        }
        if (hintIdx1 < 0) return;

        hintsRemaining--;
        saveProgressNow(); // Save hint reduction immediately
        updateHintBadge();
        canFlip = false;

        flipToFront(hintIdx1);
        flipToFront(hintIdx2);
        applyGlowPulse(cardViews[hintIdx1]);
        applyGlowPulse(cardViews[hintIdx2]);

        final int h1 = hintIdx1;
        final int h2 = hintIdx2;
        handler.postDelayed(() -> {
            flipToBack(h1);
            flipToBack(h2);
            canFlip = true;
        }, 1200);
    }

    private void applyGlowPulse(View card) {
        ObjectAnimator glow = ObjectAnimator.ofFloat(card, "elevation", 4f, 24f, 4f);
        glow.setDuration(1200);
        glow.start();
        ObjectAnimator sx = ObjectAnimator.ofFloat(card, "scaleX", 1f, 1.08f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(card, "scaleY", 1f, 1.08f, 1f);
        sx.setDuration(1200); sy.setDuration(1200);
        sx.start(); sy.start();
    }

    private void updateHintBadge() {
        tvHintCount.setText(String.valueOf(hintsRemaining));
        if (hintsRemaining == 0) {
            tvHintCount.setBackgroundResource(R.drawable.hint_badge_bg_empty);
            btnHint.setAlpha(0.4f);
        } else if (hintsRemaining <= 2) {
            tvHintCount.setBackgroundTintList(
                    ColorStateList.valueOf(Color.parseColor("#FF7043")));
            tvHintCount.setAlpha(1.0f);
            btnHint.setAlpha(1.0f);
        } else {
            tvHintCount.setBackgroundResource(R.drawable.hint_badge_bg);
            tvHintCount.setBackgroundTintList(null);
            tvHintCount.setAlpha(1.0f);
            btnHint.setAlpha(1.0f);
        }
    }

    // ── Quit Dialog ────────────────────────────────────────────────────────────

    private void showQuitDialog() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_quit_game, null);
        AlertDialog d = new AlertDialog.Builder(this).setView(v).setCancelable(true).create();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        TextView tvAutosave = v.findViewById(R.id.tv_autosave_status);
        boolean autosaveOn = prefs.getBoolean(MainActivity.KEY_AUTOSAVE, false);
        if (autosaveOn) {
            tvAutosave.setText("✓ AUTOSAVE IS ON — progress will be saved");
            tvAutosave.setTextColor(Color.parseColor("#4CAF50")); // green
        } else {
            tvAutosave.setText("⚠ AUTOSAVE IS DISABLED");
            tvAutosave.setTextColor(Color.parseColor("#9E9E9E")); // grey
        }

        v.findViewById(R.id.btn_stay).setOnClickListener(x -> d.dismiss());
        v.findViewById(R.id.btn_quit).setOnClickListener(x -> {
            d.dismiss();
            stopTimer();
            releaseMusic();
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        d.show();
    }

    // ── Win ────────────────────────────────────────────────────────────────────

    private void onGameWon() {
        // 1. Record win FIRST before anything else - must be synchronous commit
        int gamesCompleted = prefs.getInt("games_completed", 0) + 1;
        int totalMemes = prefs.getInt(MainActivity.KEY_MEMES_FOUND, 0) + numPairs;
        int currentLevel = prefs.getInt(MainActivity.KEY_LEVEL, 1);

        prefs.edit()
                .putInt("games_completed", gamesCompleted)
                .putInt(MainActivity.KEY_MEMES_FOUND, totalMemes)
                .putInt(MainActivity.KEY_LEVEL, Math.min(currentLevel + 1, 25))
                .putBoolean("mid_game_active", false)
                .remove("mid_card_order")
                .remove("mid_matched")
                .remove("mid_moves")
                .remove("mid_time")
                .remove("mid_hints")
                .commit(); // Synchronous write

        // 2. Play victory sound and show dialog
        playSfxOnce(R.raw.pvz_victory);
        showLevelCompleteDialog();
    }

    private void showLevelCompleteDialog() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_level_complete, null);
        AlertDialog d = new AlertDialog.Builder(this).setView(v).setCancelable(false).create();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        ImageView ivMeme = v.findViewById(R.id.iv_victory_meme);
        ImageView s1 = v.findViewById(R.id.iv_star_1);
        ImageView s2 = v.findViewById(R.id.iv_star_2);
        ImageView s3 = v.findViewById(R.id.iv_star_3);

        // Rating logic
        int perfect = numPairs + (numPairs / 2);
        if (moveCount > perfect + 10) s3.setAlpha(0.2f);
        if (moveCount > perfect + 20) s2.setAlpha(0.2f);

        // Random Victory Image
        int[] victors = {
            getResources().getIdentifier("victory01", "drawable", getPackageName()),
            getResources().getIdentifier("victory02", "drawable", getPackageName()),
            getResources().getIdentifier("victory03", "drawable", getPackageName()),
            getResources().getIdentifier("victory04", "drawable", getPackageName()),
            getResources().getIdentifier("victory05", "drawable", getPackageName()),
            getResources().getIdentifier("victory06", "drawable", getPackageName())
        };
        List<Integer> validVictors = new ArrayList<>();
        for (int res : victors) if (res != 0) validVictors.add(res);
        
        if (!validVictors.isEmpty()) {
            ivMeme.setImageResource(validVictors.get(rng.nextInt(validVictors.size())));
        } else {
            ivMeme.setImageResource(R.drawable.ic_mememory_icon); // Fallback
        }

        v.findViewById(R.id.btn_next_level).setOnClickListener(x -> {
            d.dismiss();
            initFreshGame();
        });
        v.findViewById(R.id.btn_return_menu).setOnClickListener(x -> {
            d.dismiss();
            goHome();
        });

        d.show();
    }

    private void goHome() {
        showQuitDialog();
    }

    // ── Music ──────────────────────────────────────────────────────────────────

    private void startMusic() {
        if (!prefs.getBoolean(MainActivity.KEY_MUSIC, true)) return;
        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer.create(this, R.raw.game_music);
                if (mediaPlayer != null) {
                    mediaPlayer.setLooping(true);
                    mediaPlayer.setVolume(0.7f, 0.7f);
                }
            }
            if (mediaPlayer != null && !mediaPlayer.isPlaying()) mediaPlayer.start();
        } catch (Exception e) { mediaPlayer = null; }
    }

    private void pauseMusic() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) mediaPlayer.pause();
    }

    private void releaseMusic() {
        if (mediaPlayer != null) {
            try { mediaPlayer.stop(); } catch (Exception ignored) {}
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    // ── Sound effects ──────────────────────────────────────────────────────────

    private void playCardTap() {
        if (!prefs.getBoolean(MainActivity.KEY_SOUND, true)) return;
        try {
            MediaPlayer tap = MediaPlayer.create(this, R.raw.card_tap);
            if (tap != null) {
                tap.setOnCompletionListener(MediaPlayer::release);
                tap.start();
            }
        } catch (Exception ignored) {}
    }

    private void playSfxOnce(int resId) {
        if (!prefs.getBoolean(MainActivity.KEY_SOUND, true)) return;
        releaseSfx();
        try {
            sfxPlayer = MediaPlayer.create(this, resId);
            if (sfxPlayer != null) {
                sfxPlayer.setOnCompletionListener(mp -> { mp.release(); sfxPlayer = null; });
                sfxPlayer.start();
            }
        } catch (Exception ignored) {}
    }

    private void releaseSfx() {
        if (sfxPlayer != null) {
            try { sfxPlayer.stop(); } catch (Exception ignored) {}
            sfxPlayer.release();
            sfxPlayer = null;
        }
    }

    // ── State persistence ──────────────────────────────────────────────────────

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (cards == null || cards.isEmpty()) return;

        int[]     order   = new int[cards.size()];
        boolean[] matched = new boolean[cards.size()];

        for (int i = 0; i < cards.size(); i++) {
            order[i]   = cards.get(i).getImageRes();
            matched[i] = cards.get(i).isMatched();
        }

        out.putIntArray("mid_card_order",   order);
        out.putBooleanArray("mid_matched",  matched);
        out.putInt("mid_moves",             moveCount);
        out.putLong("mid_time",             elapsedSeconds);
        out.putInt("mid_hints",             hintsRemaining);
        out.putInt("mid_difficulty",        currentDifficulty);
        out.putInt("mid_cols",              gridCols);
    }

    private void saveProgressNow() {
        if (cards == null || cards.isEmpty()) return;
        JSONArray matchedArr = new JSONArray();
        JSONArray orderArrJson = new JSONArray();

        for (int i = 0; i < cards.size(); i++) {
            orderArrJson.put(cards.get(i).getImageRes());
            if (cards.get(i).isMatched()) matchedArr.put(i);
        }

        prefs.edit()
                .putString("mid_card_order", orderArrJson.toString())
                .putString("mid_matched",    matchedArr.toString())
                .putInt("mid_moves",         moveCount)
                .putLong("mid_time",         elapsedSeconds)
                .putInt("mid_hints",         hintsRemaining)
                .putInt("mid_difficulty",    currentDifficulty)
                .putInt("mid_cols",          gridCols)
                .putBoolean("mid_game_active", true)
                .apply();
    }

    private void restoreFromBundle(Bundle b) {
        int[]     order   = b.getIntArray("mid_card_order");
        boolean[] matched = b.getBooleanArray("mid_matched");

        moveCount         = b.getInt("mid_moves", 0);
        elapsedSeconds    = b.getLong("mid_time", 0);
        hintsRemaining    = b.getInt("mid_hints", 5);
        currentDifficulty = b.getInt("mid_difficulty", 1);
        gridCols          = b.getInt("mid_cols", 4);
        numPairs          = (order != null) ? order.length / 2 : 8;
        difficultyName    = currentDifficulty == 3 ? "Hard" : currentDifficulty == 2 ? "Medium" : "Easy";

        rebuildGrid(order, matched);
    }

    private void restoreFromPrefs() {
        try {
            JSONArray orderJson = new JSONArray(prefs.getString("mid_card_order", "[]"));
            JSONArray matchedJson = new JSONArray(prefs.getString("mid_matched", "[]"));

            int[] order = new int[orderJson.length()];
            for (int i = 0; i < orderJson.length(); i++) order[i] = orderJson.getInt(i);

            boolean[] matched = new boolean[order.length];
            for (int i = 0; i < matchedJson.length(); i++) matched[matchedJson.getInt(i)] = true;

            moveCount         = prefs.getInt("mid_moves", 0);
            elapsedSeconds    = prefs.getLong("mid_time", 0);
            hintsRemaining    = prefs.getInt("mid_hints", 5);
            currentDifficulty = prefs.getInt("mid_difficulty", 1);
            gridCols          = prefs.getInt("mid_cols", 4);
            numPairs          = order.length / 2;
            difficultyName    = currentDifficulty == 3 ? "Hard" : currentDifficulty == 2 ? "Medium" : "Easy";

            rebuildGrid(order, matched);
        } catch (JSONException e) {
            e.printStackTrace();
            initFreshGame();
        }
    }

    private void rebuildGrid(int[] order, boolean[] matched) {
        cards = new ArrayList<>();
        for (int res : order) cards.add(new MemoryCard(res));

        gridCards.removeAllViews();
        gridCards.setColumnCount(gridCols);

        cardViews = new FrameLayout[cards.size()];
        for (int i = 0; i < cards.size(); i++) {
            gridCards.addView(createCardView(i));
        }

        matchCount = 0;
        for (int i = 0; i < cards.size(); i++) {
            if (matched[i]) {
                cards.get(i).setMatched(true);
                cards.get(i).setFaceUp(true);
                matchCount++;
                highlightMatchedCard(i);
                showCardFaceUp(cardViews[i], i);
            }
        }
        matchCount /= 2;

        flippedCards.clear();
        canFlip = true;
        updateStats();
        updateHintBadge();
        startTimer();
    }

    private View createCardView(int i) {
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        float density   = getResources().getDisplayMetrics().density;
        int margin      = (int)((gridCols <= 4 ? 4 : gridCols <= 6 ? 3 : 2) * density);
        int cardSize    = (screenWidth - (int)(16 * density) - margin * gridCols * 2) / gridCols;

        float cardSizeDp  = cardSize / density;
        float starSp      = Math.max(10f, cardSizeDp / 3f);

        FrameLayout card = (FrameLayout) getLayoutInflater().inflate(R.layout.item_card, gridCards, false);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = cardSize; p.height = cardSize;
        p.setMargins(margin, margin, margin, margin);
        card.setLayoutParams(p);

        ((ImageView) card.findViewById(R.id.img_card_front)).setImageResource(cards.get(i).getImageRes());
        ((TextView) card.findViewById(R.id.tv_star)).setTextSize(TypedValue.COMPLEX_UNIT_SP, starSp);
        card.findViewById(R.id.card_front_container).setClipToOutline(true);
        card.setCameraDistance(8000 * density);

        card.setOnClickListener(v -> onCardClicked(i));
        cardViews[i] = card;
        return card;
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void updateStats() {
        tvMatches.setText(matchCount + " / " + numPairs);
        tvMoves.setText(String.valueOf(moveCount));
    }

    private int getRevealImage(int cardResId) {
        for (int i = 0; i < CARD_IMAGES.length; i++) {
            if (CARD_IMAGES[i] == cardResId) return REVEAL_IMAGES[i];
        }
        return cardResId;
    }

    private void startTimer() {
        stopTimer();
        timerBaseMs = System.currentTimeMillis() - (elapsedSeconds * 1000L);
        timerRunnable = new Runnable() {
            @Override public void run() {
                elapsedSeconds = (System.currentTimeMillis() - timerBaseMs) / 1000L;
                updateTimerDisplay(elapsedSeconds);
                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.post(timerRunnable);
    }

    private void stopTimer() {
        if (timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
    }

    private void updateTimerDisplay(long seconds) {
        if (tvTimer == null) return;
        long minutes = seconds / 60;
        long secs = seconds % 60;
        tvTimer.setText(String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, secs));
    }

    private boolean isGameWon() {
        if (cards == null) return false;
        for (MemoryCard c : cards)
            if (!c.isMatched()) return false;
        return true;
    }

    private void showCardFaceUp(View cardView, int index) {
        cardView.findViewById(R.id.card_back_container).setVisibility(View.GONE);
        cardView.findViewById(R.id.card_front_container).setVisibility(View.VISIBLE);
    }
}
