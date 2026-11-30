package edu.hitsz.aircraftwar2026.activity;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.dao.ScoreRecord;
import edu.hitsz.aircraftwar2026.dao.SqliteScoreDao;
import edu.hitsz.aircraftwar2026.network.ApiClient;
import edu.hitsz.aircraftwar2026.network.ServerConfig;

import java.time.LocalDateTime;

/**
 * Account login, registration, server configuration, and Cloud Save sync screen.
 */
public class AccountActivity extends AppCompatActivity {

    private ServerConfig serverConfig;
    private ApiClient apiClient;
    private SqliteScoreDao scoreDao;

    private EditText etHost;
    private EditText etHttpPort;
    private EditText etUsername;
    private EditText etPassword;
    private TextView tvAuthStatus;
    private TextView tvCloudSaveInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account);

        serverConfig = new ServerConfig(this);
        apiClient = new ApiClient(serverConfig);
        scoreDao = new SqliteScoreDao(this);

        etHost = findViewById(R.id.et_acc_host);
        etHttpPort = findViewById(R.id.et_acc_http_port);
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        tvAuthStatus = findViewById(R.id.tv_auth_status);
        tvCloudSaveInfo = findViewById(R.id.tv_cloud_save_info);

        etHost.setText(serverConfig.getHost());
        etHttpPort.setText(String.valueOf(serverConfig.getHttpPort()));
        etUsername.setText(serverConfig.getUsername());

        findViewById(R.id.btn_account_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_save_server).setOnClickListener(v -> saveServerSettings());
        findViewById(R.id.btn_login).setOnClickListener(v -> doLogin());
        findViewById(R.id.btn_register).setOnClickListener(v -> doRegister());
        findViewById(R.id.btn_logout).setOnClickListener(v -> doLogout());
        findViewById(R.id.btn_upload_save).setOnClickListener(v -> uploadCloudSave());
        findViewById(R.id.btn_restore_save).setOnClickListener(v -> restoreCloudSave());

        refreshUiState();
        if (serverConfig.isLoggedIn()) {
            restoreCloudSave();
        }
    }

    private void saveServerSettings() {
        String host = etHost.getText().toString().trim();
        int httpPort = ServerConfig.DEFAULT_HTTP_PORT;
        try {
            httpPort = Integer.parseInt(etHttpPort.getText().toString().trim());
        } catch (NumberFormatException ignored) {
        }
        serverConfig.saveServer(host, httpPort, serverConfig.getSocketPort());
        Toast.makeText(this, "已保存服务端地址: " + serverConfig.getHttpBaseUrl(), Toast.LENGTH_SHORT).show();
    }

    private void doLogin() {
        saveServerSettings();
        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString();
        apiClient.login(user, pass, new ApiClient.ApiCallback<ApiClient.AuthResponse>() {
            @Override
            public void onSuccess(ApiClient.AuthResponse data) {
                runOnUiThread(() -> {
                    serverConfig.saveAuth(data.username, data.token);
                    refreshUiState();
                    applyAndDisplayCloudSave(data.save);
                    Toast.makeText(AccountActivity.this, "登录成功，欢迎 " + data.username, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(AccountActivity.this, "登录失败: " + message, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void doRegister() {
        saveServerSettings();
        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString();
        apiClient.register(user, pass, new ApiClient.ApiCallback<ApiClient.AuthResponse>() {
            @Override
            public void onSuccess(ApiClient.AuthResponse data) {
                runOnUiThread(() -> {
                    serverConfig.saveAuth(data.username, data.token);
                    refreshUiState();
                    applyAndDisplayCloudSave(data.save);
                    Toast.makeText(AccountActivity.this, "注册并登录成功", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(AccountActivity.this, "注册失败: " + message, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void doLogout() {
        serverConfig.clearAuth();
        refreshUiState();
        tvCloudSaveInfo.setText("已退出登录，登录后可同步云存档。");
        Toast.makeText(this, "已退出登录", Toast.LENGTH_SHORT).show();
    }

    private void uploadCloudSave() {
        if (!serverConfig.isLoggedIn()) {
            Toast.makeText(this, "请先登录账号", Toast.LENGTH_SHORT).show();
            return;
        }
        ApiClient.CloudSaveDto dto = new ApiClient.CloudSaveDto();
        dto.username = serverConfig.getUsername();
        dto.bestEasy = scoreDao.getBestScore(Difficulty.EASY);
        dto.bestNormal = scoreDao.getBestScore(Difficulty.NORMAL);
        dto.bestHard = scoreDao.getBestScore(Difficulty.HARD);
        dto.preferredDifficulty = Difficulty.NORMAL.getCode();
        dto.musicEnabled = serverConfig.isMusicEnabled();
        dto.totalGames = serverConfig.getTotalGames();

        apiClient.uploadCloudSave(dto, new ApiClient.ApiCallback<ApiClient.CloudSaveDto>() {
            @Override
            public void onSuccess(ApiClient.CloudSaveDto data) {
                runOnUiThread(() -> {
                    applyAndDisplayCloudSave(data);
                    Toast.makeText(AccountActivity.this, "云存档上传成功", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(AccountActivity.this, "上传失败: " + message, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void restoreCloudSave() {
        if (!serverConfig.isLoggedIn()) {
            Toast.makeText(this, "请先登录账号", Toast.LENGTH_SHORT).show();
            return;
        }
        apiClient.fetchCloudSave(new ApiClient.ApiCallback<ApiClient.CloudSaveDto>() {
            @Override
            public void onSuccess(ApiClient.CloudSaveDto data) {
                runOnUiThread(() -> {
                    applyAndDisplayCloudSave(data);
                    if (data != null) {
                        serverConfig.setMusicEnabled(data.musicEnabled);
                        serverConfig.setTotalGames(Math.max(serverConfig.getTotalGames(), data.totalGames));
                        mergeCloudBestToLocal(Difficulty.EASY, data.bestEasy, data.username);
                        mergeCloudBestToLocal(Difficulty.NORMAL, data.bestNormal, data.username);
                        mergeCloudBestToLocal(Difficulty.HARD, data.bestHard, data.username);
                    }
                    Toast.makeText(AccountActivity.this, "已从云端恢复存档与最高分", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(AccountActivity.this, "恢复失败: " + message, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void mergeCloudBestToLocal(Difficulty diff, int cloudBest, String username) {
        if (cloudBest > scoreDao.getBestScore(diff)) {
            scoreDao.addScore(diff, new ScoreRecord(username, cloudBest, LocalDateTime.now()));
        }
    }

    private void applyAndDisplayCloudSave(ApiClient.CloudSaveDto save) {
        if (save == null) {
            return;
        }
        tvCloudSaveInfo.setText(
                "账号：" + save.username
                + "\n简单最高分：" + save.bestEasy
                + " | 普通最高分：" + save.bestNormal
                + " | 困难最高分：" + save.bestHard
                + "\n总对局数：" + save.totalGames
                + " | 音乐开关：" + (save.musicEnabled ? "开" : "关")
                + "\n最近同步：" + (save.updatedAt != null ? save.updatedAt : "-"));
    }

    private void refreshUiState() {
        if (serverConfig.isLoggedIn()) {
            tvAuthStatus.setText("当前状态：已登录 (" + serverConfig.getUsername() + ")");
        } else {
            tvAuthStatus.setText("当前状态：未登录（游客模式）");
        }
    }
}
