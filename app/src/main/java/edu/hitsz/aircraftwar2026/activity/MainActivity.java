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
 */
public class MainActivity extends AppCompatActivity {

    private ServerConfig serverConfig;
    private ApiClient apiClient;

    private Switch switchMusic;
    private TextView tvUserBadge;
    private TextView tvDailyTitle;
    private TextView tvDailyBody;

    private DailyChallengeConfig currentDailyConfig;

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

        switchMusic.setChecked(serverConfig.isMusicEnabled());
        switchMusic.setOnCheckedChangeListener((btn, checked) -> serverConfig.setMusicEnabled(checked));

        findViewById(R.id.btn_easy).setOnClickListener(v -> launchGame(Difficulty.EASY, null));
        findViewById(R.id.btn_normal).setOnClickListener(v -> launchGame(Difficulty.NORMAL, null));
        findViewById(R.id.btn_hard).setOnClickListener(v -> launchGame(Difficulty.HARD, null));

        findViewById(R.id.btn_daily_challenge).setOnClickListener(v -> startDailyChallenge());
        findViewById(R.id.btn_refresh_daily).setOnClickListener(v -> loadDailyChallenge(true));

        findViewById(R.id.btn_online_battle).setOnClickListener(v ->
                startActivity(new Intent(this, OnlineLobbyActivity.class)));
        findViewById(R.id.btn_leaderboard).setOnClickListener(v ->
                startActivity(new Intent(this, RankActivity.class)));
        findViewById(R.id.btn_account).setOnClickListener(v ->
                startActivity(new Intent(this, AccountActivity.class)));

        loadDailyChallenge(false);
    }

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

    private void startDailyChallenge() {
        DailyChallengeConfig cfg = currentDailyConfig != null ? currentDailyConfig : buildOfflineDailyFallback();
        Difficulty diff = Difficulty.fromCode(cfg.difficulty);
        launchGame(diff, cfg);
    }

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
