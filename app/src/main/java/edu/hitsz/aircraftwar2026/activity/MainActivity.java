package edu.hitsz.aircraftwar2026.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.DailyChallengeConfig;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.network.ApiClient;
import edu.hitsz.aircraftwar2026.network.ServerConfig;

/**
 * Main hub activity:
 * - Single-player 3 difficulties + music toggle (Lab 3)
 * - Local SQLite & Cloud Leaderboard entry (Lab 4 + Lab 5)
 * - TCP Socket 2-player online battle lobby (Lab 5)
 * - Account login & Cloud Save (Lab 5)
 * - Daily Challenge & Announcement fetched from server /api/daily (Lab 5)
 *
 * <p>中文说明（实验五）：本页同时是网络功能的入口。
 * 「双人实时联机对战」进入 OnlineLobbyActivity 收集连接参数，
 * 「本地 / 云端排行榜」进入 RankActivity（数据源在那边切换），
 * 「账号与云存档」进入 AccountActivity。
 * 每日挑战卡片在启动时请求 /api/daily，失败时退回内置的离线配置；
 * 网络回调不在主线程，loadDailyChallenge 内部统一切回主线程再更新控件。
 */
public class MainActivity extends AppCompatActivity {

    // 服务端地址、令牌与偏好统一由 ServerConfig 持久化，REST 请求交给 ApiClient。
    private ServerConfig serverConfig;
    private ApiClient apiClient;

    // 主页展示控件：音乐开关、登录状态徽标、每日挑战标题与正文。
    private Switch switchMusic;
    private TextView tvUserBadge;
    private TextView tvDailyTitle;
    private TextView tvDailyBody;

    // 最近一次拉取成功或离线兜底的每日挑战参数，供「进入每日挑战」复用。
    private DailyChallengeConfig currentDailyConfig;

    /**
     * 绑定主页控件并注册各个入口。
     *
     * <p>实验五改动：音乐开关改为经 ServerConfig 读写，与账号页、结算页共用同一份偏好；
     * 新增每日挑战卡片、联机大厅与账号页；启动时静默拉取一次每日公告。
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        serverConfig = new ServerConfig(this);
        apiClient = new ApiClient(serverConfig);

        switchMusic = findViewById(R.id.switch_music);
        tvUserBadge = findViewById(R.id.tv_user_badge);
        tvDailyTitle = findViewById(R.id.tv_daily_title);
        tvDailyBody = findViewById(R.id.tv_daily_body);

        // 与账号页、结算页共用 ServerConfig 中的同一份音乐偏好，不再直接操作 SharedPreferences。
        switchMusic.setChecked(serverConfig.isMusicEnabled());
        switchMusic.setOnCheckedChangeListener((btn, checked) -> serverConfig.setMusicEnabled(checked));

        findViewById(R.id.btn_easy).setOnClickListener(v -> launchGame(Difficulty.EASY, null));
        findViewById(R.id.btn_normal).setOnClickListener(v -> launchGame(Difficulty.NORMAL, null));
        findViewById(R.id.btn_hard).setOnClickListener(v -> launchGame(Difficulty.HARD, null));

        // 每日挑战入口复用最近一次拉到的配置；刷新按钮显式提示拉取结果。
        findViewById(R.id.btn_daily_challenge).setOnClickListener(v -> startDailyChallenge());
        findViewById(R.id.btn_refresh_daily).setOnClickListener(v -> loadDailyChallenge(true));

        // 实验五入口：联机大厅、排行榜、账号页均不附加 extra，由目标页面自行读取 ServerConfig。
        findViewById(R.id.btn_online_battle).setOnClickListener(v ->
                startActivity(new Intent(this, OnlineLobbyActivity.class)));
        findViewById(R.id.btn_leaderboard).setOnClickListener(v ->
                startActivity(new Intent(this, RankActivity.class)));
        findViewById(R.id.btn_account).setOnClickListener(v ->
                startActivity(new Intent(this, AccountActivity.class)));

        // 启动时静默拉取：showToast=false，失败不打断用户，界面直接显示离线配置。
        loadDailyChallenge(false);
    }

    /**
     * 从账号页或结算页返回时重新同步界面：登录状态与服务端地址可能已变化，
     * 音乐开关也可能被其他页面改写。只读 ServerConfig，不发起网络请求。
     */
    @Override
    protected void onResume() {
        super.onResume();
        switchMusic.setChecked(serverConfig.isMusicEnabled());
        if (serverConfig.isLoggedIn()) {
            tvUserBadge.setText("已登录飞行员：" + serverConfig.getUsername()
                    + " · 服务端 " + serverConfig.getHost() + ":" + serverConfig.getHttpPort());
        } else {
            tvUserBadge.setText("游客模式 · 服务端 " + serverConfig.getHost() + ":" + serverConfig.getHttpPort());
        }
    }

    /**
     * 异步拉取每日挑战与公告。
     *
     * <p>成功路径把结果存入 currentDailyConfig，并刷新标题与正文两个控件；
     * 失败路径只在没有缓存时构造离线配置，已有缓存则沿用，避免一次断网覆盖掉刚拉到的内容。
     * ApiClient 回调在 OkHttp 线程，所有控件更新都包在 runOnUiThread 中。
     * showToast 只控制是否提示，不影响数据写入。
     */
    private void loadDailyChallenge(boolean showToast) {
        apiClient.fetchDailyChallenge(new ApiClient.ApiCallback<DailyChallengeConfig>() {
            @Override
            public void onSuccess(DailyChallengeConfig data) {
                runOnUiThread(() -> {
                    currentDailyConfig = data;
                    tvDailyTitle.setText(data.announcementTitle != null ? data.announcementTitle : "每日挑战");
                    tvDailyBody.setText(data.challengeTitle + "\n" + data.announcementBody);
                    if (showToast) {
                        Toast.makeText(MainActivity.this, "已拉取今日挑战与公告", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    if (currentDailyConfig == null) {
                        currentDailyConfig = buildOfflineDailyFallback();
                    }
                    tvDailyTitle.setText(currentDailyConfig.announcementTitle);
                    tvDailyBody.setText(currentDailyConfig.challengeTitle + "\n（离线缓存模式：启动服务端后点击「刷新公告」即可同步）");
                    if (showToast) {
                        Toast.makeText(MainActivity.this, "服务端未连通，使用本地每日挑战配置", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 构造离线兜底的每日挑战参数：NORMAL 难度、刷怪间隔 0.85 倍、Boss 在 240 分登场、
     * 掉落率加成 0.15，date 标记为 LOCAL 供 HUD 显示。
     * 每次返回新对象，不读取网络或磁盘。
     */
    private DailyChallengeConfig buildOfflineDailyFallback() {
        DailyChallengeConfig cfg = new DailyChallengeConfig();
        cfg.date = "LOCAL";
        cfg.announcementTitle = "每日挑战 · 本地预设";
        cfg.challengeTitle = "极速突围：敌机刷怪加速 15%，Boss 240 分登场";
        cfg.announcementBody = "离线模式同样可以体验每日挑战，联机对战与云排行榜请启动 PC 服务端。";
        cfg.difficulty = "NORMAL";
        cfg.enemySpawnScale = 0.85;
        cfg.enemyHpScale = 1.0;
        cfg.bossScoreThreshold = 240;
        cfg.supplyDropBonus = 0.15;
        return cfg;
    }

    /**
     * 用最近一次拉到的参数启动一局单人游戏。
     * 没有缓存时用离线配置兜底；难度取配置里的字段，无法识别的值由
     * Difficulty.fromCode 回退成 EASY。
     */
    private void startDailyChallenge() {
        DailyChallengeConfig cfg = currentDailyConfig != null ? currentDailyConfig : buildOfflineDailyFallback();
        Difficulty diff = Difficulty.fromCode(cfg.difficulty);
        launchGame(diff, cfg);
    }

    /**
     * 单机启动入口：把难度与音乐开关塞进 Intent。
     * dailyConfig 为 null 表示普通模式；非 null 时额外携带 EXTRA_DAILY_CHALLENGE
     *（Serializable），GameActivity 据此启用每日挑战修正。
     */
    private void launchGame(Difficulty difficulty, DailyChallengeConfig dailyConfig) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.getCode());
        intent.putExtra(GameActivity.EXTRA_MUSIC_ENABLED, switchMusic.isChecked());
        if (dailyConfig != null) {
            intent.putExtra(GameActivity.EXTRA_DAILY_CHALLENGE, dailyConfig);
        }
        startActivity(intent);
    }
}
