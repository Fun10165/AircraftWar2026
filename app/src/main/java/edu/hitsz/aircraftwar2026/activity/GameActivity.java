package edu.hitsz.aircraftwar2026.activity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.BaseGame;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.application.EasyGame;
import edu.hitsz.aircraftwar2026.application.HardGame;
import edu.hitsz.aircraftwar2026.application.NormalGame;
import edu.hitsz.aircraftwar2026.music.AudioController;

/**
 * Hosts BaseGame SurfaceView, manages AudioController lifecycle, and receives game-over messages via Main Looper Handler.
 */
public class GameActivity extends AppCompatActivity {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";

    private Difficulty difficulty;
    private boolean musicEnabled;
    private BaseGame gameView;
    private AudioController audioController;

    private final Handler mainHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                int score = msg.getData().getInt(BaseGame.KEY_SCORE, 0);
                int survivalSeconds = msg.getData().getInt(BaseGame.KEY_SURVIVAL_SECONDS, 0);
                onSinglePlayerGameOver(score, survivalSeconds);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        difficulty = Difficulty.fromCode(getIntent().getStringExtra(EXTRA_DIFFICULTY));
        musicEnabled = getIntent().getBooleanExtra(EXTRA_MUSIC_ENABLED, true);
        audioController = new AudioController(this, musicEnabled);

        gameView = createGameByDifficulty(difficulty);
        gameView.setAudioCallback(audioController);

        FrameLayout container = findViewById(R.id.game_container);
        container.addView(gameView);
    }

    private BaseGame createGameByDifficulty(Difficulty diff) {
        switch (diff) {
            case HARD:
                return new HardGame(this, mainHandler);
            case NORMAL:
                return new NormalGame(this, mainHandler);
            case EASY:
            default:
                return new EasyGame(this, mainHandler);
        }
    }

    private void onSinglePlayerGameOver(int score, int survivalSeconds) {
        if (isFinishing()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("游戏结束")
                .setMessage("难度：" + difficulty.getDisplayName()
                        + "\n本局得分：" + score
                        + "\n存活时长：" + survivalSeconds + " 秒")
                .setCancelable(false)
                .setPositiveButton("返回主界面", (d, w) -> finish())
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (gameView != null) {
            gameView.pauseGame();
        }
        if (audioController != null) {
            audioController.pause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (gameView != null) {
            gameView.resumeGame();
        }
        if (audioController != null) {
            audioController.resume();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gameView != null) {
            gameView.stopGame();
        }
        if (audioController != null) {
            audioController.release();
        }
        mainHandler.removeCallbacksAndMessages(null);
    }
}
