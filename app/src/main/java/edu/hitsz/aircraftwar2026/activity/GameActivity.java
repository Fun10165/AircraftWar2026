package edu.hitsz.aircraftwar2026.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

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
 * Hosts BaseGame SurfaceView, pause menu with live enemy kill stats, AudioController lifecycle,
 * Main Looper Handler game-over handling, and SQLite leaderboard persistence.
 */
public class GameActivity extends AppCompatActivity {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";

    private Difficulty difficulty;
    private boolean musicEnabled;
    private boolean userPaused = false;
    private boolean isGameOver = false;

    private FrameLayout gameContainer;
    private Button btnPause;
    private View pauseOverlay;
    private TextView tvPauseStats;

    private BaseGame gameView;
    private AudioController audioController;
    private ScoreDao scoreDao;

    private final Handler mainHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                Bundle b = msg.getData();
                int score = b.getInt(BaseGame.KEY_SCORE, 0);
                int survivalSeconds = b.getInt(BaseGame.KEY_SURVIVAL_SECONDS, 0);
                int mob = b.getInt(BaseGame.KEY_MOB_KILLED, 0);
                int elite = b.getInt(BaseGame.KEY_ELITE_KILLED, 0);
                int sharp = b.getInt(BaseGame.KEY_SHARP_KILLED, 0);
                int ace = b.getInt(BaseGame.KEY_ACE_KILLED, 0);
                int boss = b.getInt(BaseGame.KEY_BOSS_KILLED, 0);
                onGameOver(score, survivalSeconds, mob, elite, sharp, ace, boss);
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

        gameContainer = findViewById(R.id.game_container);
        btnPause = findViewById(R.id.btn_pause);
        pauseOverlay = findViewById(R.id.pause_overlay);
        tvPauseStats = findViewById(R.id.tv_pause_stats);

        btnPause.setOnClickListener(v -> pauseByUser());
        findViewById(R.id.btn_resume_game).setOnClickListener(v -> resumeByUser());
        findViewById(R.id.btn_restart_game).setOnClickListener(v -> restartGame());
        findViewById(R.id.btn_exit_game).setOnClickListener(v -> finish());

        mountNewGame();
    }

    private void mountNewGame() {
        if (gameView != null) {
            gameView.stopGame();
        }
        isGameOver = false;
        userPaused = false;
        pauseOverlay.setVisibility(View.GONE);
        btnPause.setVisibility(View.VISIBLE);

        gameView = createGameByDifficulty(difficulty);
        gameView.setAudioCallback(audioController);
        gameContainer.removeAllViews();
        gameContainer.addView(gameView);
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

    private void pauseByUser() {
        if (isGameOver || gameView == null) {
            return;
        }
        userPaused = true;
        gameView.pauseGame();
        audioController.pause();

        tvPauseStats.setText(
                "难度：" + difficulty.getDisplayName()
                + "\n当前得分：" + gameView.getScore()
                + "   剩余生命：" + gameView.getHeroHp()
                + "\n\n【击落机型统计】\n" + gameView.getKillSummaryText());
        pauseOverlay.setVisibility(View.VISIBLE);
    }

    private void resumeByUser() {
        if (isGameOver || gameView == null) {
            return;
        }
        userPaused = false;
        pauseOverlay.setVisibility(View.GONE);
        gameView.resumeGame();
        audioController.resume();
    }

    private void restartGame() {
        audioController.onStopAllLoopMusic();
        mountNewGame();
    }

    private void onGameOver(int score, int survivalSeconds, int mob, int elite, int sharp, int ace, int boss) {
        if (isFinishing()) {
            return;
        }
        isGameOver = true;
        userPaused = false;
        pauseOverlay.setVisibility(View.GONE);
        btnPause.setVisibility(View.GONE);

        int total = mob + elite + sharp + ace + boss;
        EditText etName = new EditText(this);
        etName.setHint("请输入玩家姓名");
        etName.setText("孙昊");

        new AlertDialog.Builder(this)
                .setTitle("游戏结束")
                .setMessage("难度：" + difficulty.getDisplayName()
                        + "\n本局得分：" + score
                        + "\n存活时长：" + survivalSeconds + " 秒"
                        + "\n\n【击落机型统计（共 " + total + " 架）】"
                        + "\n普通:" + mob + "  精英:" + elite + "  尖兵:" + sharp
                        + "\n王牌:" + ace + "  Boss:" + boss
                        + "\n\n输入姓名保存到本地 SQLite 排行榜：")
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
        if (!userPaused && !isGameOver) {
            if (gameView != null) {
                gameView.resumeGame();
            }
            if (audioController != null) {
                audioController.resume();
            }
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
