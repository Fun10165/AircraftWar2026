package edu.hitsz.aircraftwar2026.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.BaseGame;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.application.EasyGame;
import edu.hitsz.aircraftwar2026.application.HardGame;
import edu.hitsz.aircraftwar2026.application.NormalGame;
import edu.hitsz.aircraftwar2026.dao.ScoreDao;
import edu.hitsz.aircraftwar2026.dao.ScoreRecord;
import edu.hitsz.aircraftwar2026.dao.SqliteScoreDao;
import edu.hitsz.aircraftwar2026.music.AudioController;

import java.time.LocalDateTime;

/**
 * Hosts BaseGame SurfaceView, manages AudioController lifecycle, receives game-over messages via Main Looper Handler,
 * persists scores via SqliteScoreDao, and navigates to RankActivity.
 */
public class GameActivity extends AppCompatActivity {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";

    private Difficulty difficulty;
    private boolean musicEnabled;
    private BaseGame gameView;
    private AudioController audioController;
    private ScoreDao scoreDao;

    private final Handler mainHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                int score = msg.getData().getInt(BaseGame.KEY_SCORE, 0);
                int survivalSeconds = msg.getData().getInt(BaseGame.KEY_SURVIVAL_SECONDS, 0);
                onGameOver(score, survivalSeconds);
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
        scoreDao = new SqliteScoreDao(this);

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

    private void onGameOver(int score, int survivalSeconds) {
        if (isFinishing()) {
            return;
        }
        EditText etName = new EditText(this);
        etName.setHint("请输入玩家姓名");
        etName.setText("孙昊");

        new AlertDialog.Builder(this)
                .setTitle("游戏结束")
                .setMessage("难度：" + difficulty.getDisplayName()
                        + "\n本局得分：" + score
                        + "\n存活时长：" + survivalSeconds + " 秒\n输入姓名保存到本地 SQLite 排行榜：")
                .setView(etName)
                .setCancelable(false)
                .setPositiveButton("保存并查看排行榜", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = "Player";
                    }
                    scoreDao.addScore(difficulty, new ScoreRecord(name, score, LocalDateTime.now()));
                    Intent rankIntent = new Intent(this, RankActivity.class);
                    rankIntent.putExtra(RankActivity.EXTRA_DIFFICULTY, difficulty.getCode());
                    startActivity(rankIntent);
                    finish();
                })
                .setNegativeButton("直接返回", (d, w) -> finish())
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
