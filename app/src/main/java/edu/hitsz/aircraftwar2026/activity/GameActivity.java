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
 *
 * <p>中文说明（实验五）：同一个 Activity 承担三种对局。
 * 1) 普通单机：没有 EXTRA_DAILY_CHALLENGE，也没有 EXTRA_ONLINE_MODE；
 * 2) 每日挑战：携带 EXTRA_DAILY_CHALLENGE，把修正参数交给 BaseGame；
 * 3) 双人联机：EXTRA_ONLINE_MODE 为 true，先连接 Socket 并显示等待层，
 *    匹配成功后才挂载 BaseGame，期间以服务端下发的难度为准。
 *
 * <p>联机模式不提供本地暂停（对手仍在实时推进），胜负由服务端结算。
 * BattleSocketClient 的所有回调都投递到主 Looper，因此各回调内可以直接操作控件；
 * BaseGame 的状态回调则发生在渲染线程，只做异步发送，不阻塞渲染。
 */
public class GameActivity extends AppCompatActivity implements BattleSocketClient.BattleEventListener {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";

    // 实验五新增的 Intent 参数：每日挑战配置与联机连接信息，缺失时按单机对局处理。
    public static final String EXTRA_DAILY_CHALLENGE = "extra_daily_challenge";
    public static final String EXTRA_ONLINE_MODE = "extra_online_mode";
    public static final String EXTRA_SERVER_HOST = "extra_server_host";
    public static final String EXTRA_SERVER_PORT = "extra_server_port";
    public static final String EXTRA_PLAYER_NAME = "extra_player_name";
    public static final String EXTRA_ROOM_ID = "extra_room_id";

    private Difficulty difficulty;
    private boolean musicEnabled;
    // 实验五：联机开关与每日挑战参数，均在 onCreate 中从 Intent 读取。
    private boolean onlineMode;
    private DailyChallengeConfig dailyChallenge;
    private boolean userPaused = false;
    private boolean isGameOver = false;

    private FrameLayout gameContainer;
    private Button btnPause;
    private View pauseOverlay;
    private TextView tvPauseStats;
    // 实验五：联机等待层，连接、匹配、等待对手阵亡与连接错误都复用这一层。
    private View waitOverlay;
    private TextView tvWaitStatus;

    private BaseGame gameView;
    private AudioController audioController;
    private SqliteScoreDao scoreDao;
    // 实验五：联机与云同步协作者；socketClient 只在联机模式创建。
    private ServerConfig serverConfig;
    private ApiClient apiClient;
    private BattleSocketClient socketClient;
    // 联机结果的幂等标记：服务端可能重复下发 GAME_OVER，只允许弹一次结算框。
    private boolean onlineResultShown = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                Bundle b = msg.getData();
                int score = b.getInt(BaseGame.KEY_SCORE, 0);
                int survivalSeconds = b.getInt(BaseGame.KEY_SURVIVAL_SECONDS, 0);
                // 阵亡消息来自 BaseGame 渲染线程，这里已在主 Looper。
                // 联机模式只提示本方阵亡，最终胜负等服务端广播；单机模式才走完整结算。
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
        // 联机参数与每日挑战配置都是可选 extra；缺失时按普通单机处理。
        onlineMode = getIntent().getBooleanExtra(EXTRA_ONLINE_MODE, false);
        dailyChallenge = (DailyChallengeConfig) getIntent().getSerializableExtra(EXTRA_DAILY_CHALLENGE);

        gameContainer = findViewById(R.id.game_container);
        btnPause = findViewById(R.id.btn_pause);
        pauseOverlay = findViewById(R.id.pause_overlay);
        tvPauseStats = findViewById(R.id.tv_pause_stats);
        // 等待层默认隐藏，联机流程需要提示用户时才显示；取消按钮直接结束本页，
        // onDestroy 会关闭 Socket，读取线程随之退出。
        waitOverlay = findViewById(R.id.online_wait_overlay);
        tvWaitStatus = findViewById(R.id.tv_online_wait_status);

        btnPause.setOnClickListener(v -> pauseByUser());
        findViewById(R.id.btn_resume_game).setOnClickListener(v -> resumeByUser());
        findViewById(R.id.btn_restart_game).setOnClickListener(v -> restartGame());
        findViewById(R.id.btn_exit_game).setOnClickListener(v -> finish());
        // 联机等待层的取消按钮同样返回上一页，Socket 在 onDestroy 统一关闭。
        findViewById(R.id.btn_cancel_online).setOnClickListener(v -> finish());

        audioController = new AudioController(this, musicEnabled);
        scoreDao = new SqliteScoreDao(this);
        serverConfig = new ServerConfig(this);
        apiClient = new ApiClient(serverConfig);

        // 联机不提供本地暂停（对手仍在推进），先建立连接；匹配成功后才挂载游戏视图。
        // 单机路径直接挂载，保持原有行为。
        if (onlineMode) {
            btnPause.setVisibility(View.GONE);
            startOnlineFlow();
        } else {
            mountGameView(null);
        }
    }

    /**
     * 建立 Socket 连接并发送 JOIN 请求，后续流程全部由 BattleEventListener 驱动。
     *
     * <p>地址缺失时回退到 ServerConfig 中持久化的主机，端口缺失时回退到默认 Socket 端口，
     * 昵称缺失时用 Player，房间号为空表示交给服务端快速匹配。connectAndJoin 在内部读取
     * 线程完成连接与收包，本方法立即返回，不阻塞主线程。失败会通过 onError 回调回到
     * 主线程更新等待层。
     */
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

    /**
     * 创建或重建游戏视图并挂到容器上。
     *
     * <p>rivalName 只在联机模式使用，作为 HUD 上的对手名；联机时会启用 BaseGame 的
     * 对手渲染与状态监听，把本方得分、血量、坐标与阵亡转成 TCP 报文；
     * 该回调发生在 BaseGame 渲染线程，sendState/sendDead 会转投发送线程，不会卡住渲染。
     *
     * <p>副作用：停掉旧视图、隐藏暂停层、按模式决定暂停按钮可见性，并清空容器后再添加新视图。
     */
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
            // 联机状态上报：由 BaseGame 每 5 帧或得分变化时触发，这里只做转发。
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
        // 联机对局禁止本地暂停：暂停只会冻结本方，对手仍在推进，胜负由服务端裁决。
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

    /**
     * 单机与每日挑战的结算：先写本地 SQLite，再异步上传云端排行榜并同步云存档。
     *
     * <p>总对局数在弹框前自增，即使用户选择“直接返回”也已计入。
     * 两次网络调用都是 fire-and-forget（回调传 null），失败只丢网络侧记录，
     * 不影响本地保存与跳转。
     */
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
                    // 本地写入同步完成；云端上传与云存档同步异步进行，失败不会回滚本地记录。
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

    /**
     * 登录状态下把本地最高分、总对局数与音乐偏好覆盖到云端存档。
     *
     * <p>未登录直接返回，不发起请求；回调传 null 表示不关心结果。
     * 内容取自 SQLite 与 ServerConfig，不读取界面控件。
     */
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

    /**
     * 本方阵亡后的等待态：BaseGame 已自行停止，这里只显示等待层。
     *
     * <p>结算必须等服务端 GAME_OVER，避免双方同时阵亡时本地抢先给出结论。
     * onlineResultShown 保证结算框只弹一次，也避免阵亡后重复提示。
     */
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
        // 服务端确认已入房但对手未到；房间状态刷新会重复回调，这里直接覆盖文本。
        waitOverlay.setVisibility(View.VISIBLE);
        tvWaitStatus.setText(message + "\n房间号：" + roomId);
    }

    @Override
    public void onMatchStarted(String roomId, String rivalName, String serverDifficulty) {
        // 难度以服务端下发为准，覆盖大厅里的本地选择；无法识别的代码由 fromCode 回退 EASY。
        difficulty = Difficulty.fromCode(serverDifficulty);
        waitOverlay.setVisibility(View.GONE);
        Toast.makeText(this, "匹配成功！对手：" + rivalName + "（房间 " + roomId + "）", Toast.LENGTH_SHORT).show();
        mountGameView(rivalName);
    }

    @Override
    public void onRivalState(String rivalName, int score, int hp, int x, int y, boolean alive) {
        // 写入 BaseGame 的对手快照（volatile 字段），由渲染线程绘制 HUD 与对手残影。
        // 对局尚未挂载时忽略，避免匹配完成前的报文触发空指针。
        if (gameView != null) {
            gameView.updateRivalState(rivalName, score, hp, x, y, alive);
        }
    }

    @Override
    public void onRivalDead(String rivalName, int finalRivalScore) {
        // 对手阵亡只更新 HUD 与提示；本方继续游戏，直到服务端下发 GAME_OVER。
        if (gameView != null) {
            gameView.markRivalDead(finalRivalScore);
        }
        Toast.makeText(this, "对手 " + rivalName + " 已阵亡（最终得分 " + finalRivalScore + "）！", Toast.LENGTH_SHORT).show();
    }

    /**
     * 服务端权威结算：本地只负责展示与落库。
     *
     * <p>result 取值 WIN/LOSE，其余按平局展示；reason 为 DISCONNECT 表示对手断线，
     * 其他原因按双方阵亡展示。幂等：onlineResultShown 置位后重复广播直接忽略，
     * 保证结算框只弹一次。
     *
     * <p>副作用：停止游戏视图、把本方得分写入本地 SQLite、异步上传云端排行榜。
     */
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

    /**
     * 连接失败或中途断线：把原因写到等待层并弹 Toast。
     * 不主动结束 Activity，用户可用等待层的“返回大厅”按钮退出；
     * 已展示结算结果后忽略迟到的错误，避免覆盖结算界面。
     */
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
            // 关闭 TCP 连接：置位 closed、关闭 socket 并停止发送线程，读取线程随之退出。
            socketClient.close();
        }
        if (audioController != null) {
            audioController.release();
        }
        mainHandler.removeCallbacksAndMessages(null);
    }
}
