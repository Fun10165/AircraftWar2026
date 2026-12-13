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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.BaseGame;
import edu.hitsz.aircraftwar2026.application.DailyChallengeConfig;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.application.EasyGame;
import edu.hitsz.aircraftwar2026.application.HardGame;
import edu.hitsz.aircraftwar2026.application.NormalGame;
import edu.hitsz.aircraftwar2026.dao.ScoreRecord;
import edu.hitsz.aircraftwar2026.dao.SqliteScoreDao;
import edu.hitsz.aircraftwar2026.music.AudioController;
import edu.hitsz.aircraftwar2026.network.ApiClient;
import edu.hitsz.aircraftwar2026.network.BattleSocketClient;
import edu.hitsz.aircraftwar2026.network.ServerConfig;

import java.time.LocalDateTime;

/**
 * Hosts BaseGame SurfaceView for single-player, daily challenge, and online 2-player PvP battle.
 * Handles the pause menu with live kill statistics, Main Looper game-over handling,
 * SQLite leaderboard persistence, cloud sync, and socket battle events.
 */
public class GameActivity extends AppCompatActivity implements BattleSocketClient.BattleEventListener {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";
    public static final String EXTRA_DAILY_CHALLENGE = "extra_daily_challenge";
    public static final String EXTRA_ONLINE_MODE = "extra_online_mode";
    public static final String EXTRA_SERVER_HOST = "extra_server_host";
    public static final String EXTRA_SERVER_PORT = "extra_server_port";
    public static final String EXTRA_PLAYER_NAME = "extra_player_name";
    public static final String EXTRA_ROOM_ID = "extra_room_id";

    private Difficulty difficulty;
    private boolean musicEnabled;
    private boolean onlineMode;
    private DailyChallengeConfig dailyChallenge;
    private boolean userPaused = false;
    private boolean isGameOver = false;

    private FrameLayout gameContainer;
    private Button btnPause;
    private View pauseOverlay;
    private TextView tvPauseStats;
    private View waitOverlay;
    private TextView tvWaitStatus;

    private BaseGame gameView;
    private AudioController audioController;
    private SqliteScoreDao scoreDao;
    private ServerConfig serverConfig;
    private ApiClient apiClient;
    private BattleSocketClient socketClient;
    private boolean onlineResultShown = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                Bundle b = msg.getData();
                int score = b.getInt(BaseGame.KEY_SCORE, 0);
                int survivalSeconds = b.getInt(BaseGame.KEY_SURVIVAL_SECONDS, 0);
                if (onlineMode) {
                    onOnlineLocalDead(score);
                } else {
                    onSinglePlayerGameOver(score, survivalSeconds,
                            b.getInt(BaseGame.KEY_MOB_KILLED, 0),
                            b.getInt(BaseGame.KEY_ELITE_KILLED, 0),
                            b.getInt(BaseGame.KEY_SHARP_KILLED, 0),
                            b.getInt(BaseGame.KEY_ACE_KILLED, 0),
                            b.getInt(BaseGame.KEY_BOSS_KILLED, 0));
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        difficulty = Difficulty.fromCode(getIntent().getStringExtra(EXTRA_DIFFICULTY));
        musicEnabled = getIntent().getBooleanExtra(EXTRA_MUSIC_ENABLED, true);
        onlineMode = getIntent().getBooleanExtra(EXTRA_ONLINE_MODE, false);
        dailyChallenge = (DailyChallengeConfig) getIntent().getSerializableExtra(EXTRA_DAILY_CHALLENGE);

        gameContainer = findViewById(R.id.game_container);
        btnPause = findViewById(R.id.btn_pause);
        pauseOverlay = findViewById(R.id.pause_overlay);
        tvPauseStats = findViewById(R.id.tv_pause_stats);
        waitOverlay = findViewById(R.id.online_wait_overlay);
        tvWaitStatus = findViewById(R.id.tv_online_wait_status);

        btnPause.setOnClickListener(v -> pauseByUser());
        findViewById(R.id.btn_resume_game).setOnClickListener(v -> resumeByUser());
        findViewById(R.id.btn_restart_game).setOnClickListener(v -> restartGame());
        findViewById(R.id.btn_exit_game).setOnClickListener(v -> finish());
        findViewById(R.id.btn_cancel_online).setOnClickListener(v -> finish());

        audioController = new AudioController(this, musicEnabled);
        scoreDao = new SqliteScoreDao(this);
        serverConfig = new ServerConfig(this);
        apiClient = new ApiClient(serverConfig);

        if (onlineMode) {
            btnPause.setVisibility(View.GONE);
            startOnlineFlow();
        } else {
            mountGameView(null);
        }
    }

    private void startOnlineFlow() {
        waitOverlay.setVisibility(View.VISIBLE);
        tvWaitStatus.setText("正在连接对战服务器...");
        String host = getIntent().getStringExtra(EXTRA_SERVER_HOST);
        int port = getIntent().getIntExtra(EXTRA_SERVER_PORT, ServerConfig.DEFAULT_SOCKET_PORT);
        String playerName = getIntent().getStringExtra(EXTRA_PLAYER_NAME);
        String roomId = getIntent().getStringExtra(EXTRA_ROOM_ID);

        socketClient = new BattleSocketClient(this);
        socketClient.connectAndJoin(
                host != null ? host : serverConfig.getHost(),
                port,
                playerName != null ? playerName : "Player",
                roomId != null ? roomId : "",
                difficulty.getCode());
    }

    private void mountGameView(String rivalName) {
        if (gameView != null) {
            gameView.stopGame();
        }
        isGameOver = false;
        userPaused = false;
        pauseOverlay.setVisibility(View.GONE);
        btnPause.setVisibility(onlineMode ? View.GONE : View.VISIBLE);

        gameView = createGameByDifficulty(difficulty);
        gameView.setAudioCallback(audioController);
        if (dailyChallenge != null) {
            gameView.setDailyChallenge(dailyChallenge);
        }
        if (onlineMode && socketClient != null) {
            gameView.enableOnlineMode(rivalName, new BaseGame.OnlineStateListener() {
                @Override
                public void onLocalStateChanged(int score, int hp, int x, int y, boolean alive) {
                    socketClient.sendState(score, hp, x, y, alive);
                }

                @Override
                public void onLocalPlayerDead(int finalScore) {
                    socketClient.sendDead(finalScore);
                }
            });
        }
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
        if (onlineMode || isGameOver || gameView == null) {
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
        mountGameView(null);
    }

    private void onSinglePlayerGameOver(int score, int survivalSeconds,
                                        int mob, int elite, int sharp, int ace, int boss) {
        if (isFinishing()) {
            return;
        }
        isGameOver = true;
        userPaused = false;
        pauseOverlay.setVisibility(View.GONE);
        btnPause.setVisibility(View.GONE);

        int totalGames = serverConfig.incrementTotalGames();
        int total = mob + elite + sharp + ace + boss;

        EditText etName = new EditText(this);
        etName.setHint("请输入玩家姓名");
        etName.setText(serverConfig.isLoggedIn() ? serverConfig.getUsername() : "孙昊");

        new AlertDialog.Builder(this)
                .setTitle("游戏结束")
                .setMessage("难度：" + difficulty.getDisplayName()
                        + "\n本局得分：" + score
                        + "\n存活时长：" + survivalSeconds + " 秒"
                        + "\n\n【击落机型统计（共 " + total + " 架）】"
                        + "\n普通:" + mob + "  精英:" + elite + "  尖兵:" + sharp
                        + "\n王牌:" + ace + "  Boss:" + boss
                        + "\n\n输入姓名保存到本地 SQLite 并同步云端排行榜：")
                .setView(etName)
                .setCancelable(false)
                .setPositiveButton("保存并查看排行榜", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = "Player";
                    }
                    scoreDao.addScore(difficulty, new ScoreRecord(name, score, LocalDateTime.now()));
                    apiClient.uploadRank(name, score, difficulty.getCode(), survivalSeconds, null);
                    syncCloudSaveIfLoggedIn(totalGames);

                    Intent rankIntent = new Intent(this, RankActivity.class);
                    rankIntent.putExtra(RankActivity.EXTRA_DIFFICULTY, difficulty.getCode());
                    startActivity(rankIntent);
                    finish();
                })
                .setNegativeButton("直接返回", (d, w) -> finish())
                .show();
    }

    private void syncCloudSaveIfLoggedIn(int totalGames) {
        if (!serverConfig.isLoggedIn()) {
            return;
        }
        ApiClient.CloudSaveDto dto = new ApiClient.CloudSaveDto();
        dto.username = serverConfig.getUsername();
        dto.bestEasy = scoreDao.getBestScore(Difficulty.EASY);
        dto.bestNormal = scoreDao.getBestScore(Difficulty.NORMAL);
        dto.bestHard = scoreDao.getBestScore(Difficulty.HARD);
        dto.preferredDifficulty = difficulty.getCode();
        dto.musicEnabled = musicEnabled;
        dto.totalGames = totalGames;
        apiClient.uploadCloudSave(dto, null);
    }

    private void onOnlineLocalDead(int finalScore) {
        if (onlineResultShown || isFinishing()) {
            return;
        }
        waitOverlay.setVisibility(View.VISIBLE);
        tvWaitStatus.setText("我方已阵亡（得分：" + finalScore + "）\n等待对手结束战斗以公布最终胜负...");
    }

    // ============ BattleSocketClient.BattleEventListener ============

    @Override
    public void onWaiting(String roomId, String message) {
        waitOverlay.setVisibility(View.VISIBLE);
        tvWaitStatus.setText(message + "\n房间号：" + roomId);
    }

    @Override
    public void onMatchStarted(String roomId, String rivalName, String serverDifficulty) {
        difficulty = Difficulty.fromCode(serverDifficulty);
        waitOverlay.setVisibility(View.GONE);
        Toast.makeText(this, "匹配成功！对手：" + rivalName + "（房间 " + roomId + "）", Toast.LENGTH_SHORT).show();
        mountGameView(rivalName);
    }

    @Override
    public void onRivalState(String rivalName, int score, int hp, int x, int y, boolean alive) {
        if (gameView != null) {
            gameView.updateRivalState(rivalName, score, hp, x, y, alive);
        }
    }

    @Override
    public void onRivalDead(String rivalName, int finalRivalScore) {
        if (gameView != null) {
            gameView.markRivalDead(finalRivalScore);
        }
        Toast.makeText(this, "对手 " + rivalName + " 已阵亡（最终得分 " + finalRivalScore + "）！", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBattleGameOver(int myScore, int rivalScore, String rivalName, String result, String reason) {
        if (onlineResultShown || isFinishing()) {
            return;
        }
        onlineResultShown = true;
        waitOverlay.setVisibility(View.GONE);
        if (gameView != null) {
            gameView.stopGame();
        }

        String title;
        if ("WIN".equalsIgnoreCase(result)) {
            title = "联机对战胜利！";
        } else if ("LOSE".equalsIgnoreCase(result)) {
            title = "联机对战惜败";
        } else {
            title = "联机对战平局";
        }

        String playerName = getIntent().getStringExtra(EXTRA_PLAYER_NAME);
        if (playerName == null || playerName.isEmpty()) {
            playerName = "Player";
        }
        scoreDao.addScore(difficulty, new ScoreRecord(playerName, myScore, LocalDateTime.now()));
        apiClient.uploadRank(playerName, myScore, difficulty.getCode(), 0, null);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage("我方得分：" + myScore
                        + "\n对手（" + rivalName + "）得分：" + rivalScore
                        + "\n结算原因：" + ("DISCONNECT".equals(reason) ? "对手断开连接" : "双方阵亡结算"))
                .setCancelable(false)
                .setPositiveButton("返回大厅", (d, w) -> finish())
                .show();
    }

    @Override
    public void onError(String message) {
        if (isFinishing() || onlineResultShown) {
            return;
        }
        waitOverlay.setVisibility(View.VISIBLE);
        tvWaitStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
        if (socketClient != null) {
            socketClient.close();
        }
        if (audioController != null) {
            audioController.release();
        }
        mainHandler.removeCallbacksAndMessages(null);
    }
}
