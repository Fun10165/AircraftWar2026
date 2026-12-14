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
 *
 * <p>中文说明（实验五）：本页承载三件事。
 * 1) 配置 HTTP 服务端地址，即所有 /api 请求的 Base URL；
 * 2) 登录与注册，成功后把 username 与 token 写入 ServerConfig；
 * 3) 云存档上传与恢复，恢复时把云端最高分合并进本地 SQLite，总对局数取两边较大值。
 *
 * <p>网络请求由 ApiClient 的 OkHttp 异步执行，回调不在主线程；涉及回调的控件更新
 * 都包在 runOnUiThread 中。失败路径只弹 Toast，不改变已有登录状态与本地数据。
 */
public class AccountActivity extends AppCompatActivity {

    // 三个协作者：偏好与令牌存储、REST 客户端、本地最高分来源。
    private ServerConfig serverConfig;
    private ApiClient apiClient;
    private SqliteScoreDao scoreDao;

    // 服务端配置、账号凭据与云存档摘要的输入/展示控件。
    private EditText etHost;
    private EditText etHttpPort;
    private EditText etUsername;
    private EditText etPassword;
    private TextView tvAuthStatus;
    private TextView tvCloudSaveInfo;

    /**
     * 绑定控件、填入已保存的服务端地址与账号名，并注册全部按钮。
     *
     * <p>启动时先刷新登录状态文本；若本机已有 token，则自动拉取并合并一次云存档，
     * 让用户打开页面就能看到云端最新进度。
     */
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

    /**
     * 把界面上的 host 与 HTTP 端口写回 ServerConfig，Socket 端口保持不变。
     * 端口无法解析时回退到 ServerConfig.DEFAULT_HTTP_PORT。
     *
     * <p>登录与注册前会先调用本方法，保证请求发往用户刚填写的地址。
     * 后置条件：ServerConfig 中的 HTTP Base URL 与界面一致，并弹 Toast 回显实际地址。
     */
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

    /**
     * 先保存服务器配置，再用输入的用户名与密码发起异步登录。
     *
     * <p>回调在 OkHttp 工作线程，成功路径切回主线程保存 token、刷新登录状态并展示
     * 响应里的云存档快照。登录成功只“展示”云端存档，不会把云端最高分写进本地数据库，
     * 合并动作由 {@link #restoreCloudSave()} 负责。
     *
     * <p>失败路径只弹 Toast，本机已有的登录状态与本地成绩保持不变。
     */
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

    /**
     * 注册与登录共用同一组输入控件；注册成功后服务端直接返回令牌，
     * 因此按“已登录”处理：保存凭据、刷新状态并展示随响应返回的云端存档。
     *
     * <p>失败路径只提示错误信息，不写入任何凭据，也不改动本地数据。
     */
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

    /**
     * 只清除本机的 username 与 token，不通知服务端吊销令牌。
     *
     * <p>本地 SQLite 成绩与音乐偏好保留；清空后界面回到游客态，
     * 云存档区域改为提示“登录后可同步”。
     */
    private void doLogout() {
        serverConfig.clearAuth();
        refreshUiState();
        tvCloudSaveInfo.setText("已退出登录，登录后可同步云存档。");
        Toast.makeText(this, "已退出登录", Toast.LENGTH_SHORT).show();
    }

    /**
     * 把本地状态打包成 CloudSaveDto 上传：三个难度的本地最高分、总对局数与音乐开关。
     *
     * <p>前置条件：已登录（username 与 token 均存在），否则直接提示并返回。
     * preferredDifficulty 字段固定填 NORMAL，不读取本地当前难度。
     * 成功后用服务端回包刷新展示；失败只提示，本地数据保持不变。
     */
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

    /**
     * 拉取云端存档并合并到本地：音乐开关以云端为准，总对局数取本地与云端的较大值，
     * 三个难度的最高分只在云端更高时才插入一条本地记录。
     *
     * <p>前置条件：已登录。响应为 null 时只跳过合并，不抛异常。
     * 合并与写库都在主线程回调内同步执行；云端请求本身仍在 OkHttp 线程。
     */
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

    /**
     * 云端最高分严格高于本地最高分时才写入本地，避免把更低分当成新纪录。
     * 记录时间取本机当前时间：云端只同步分数，不保留原始对局时间。
     *
     * <p>前置条件：diff 非空；username 可以为空，空名由 ScoreRecord 清洗成默认玩家名。
     */
    private void mergeCloudBestToLocal(Difficulty diff, int cloudBest, String username) {
        if (cloudBest > scoreDao.getBestScore(diff)) {
            scoreDao.addScore(diff, new ScoreRecord(username, cloudBest, LocalDateTime.now()));
        }
    }

    /**
     * 渲染云端存档摘要；save 为 null（服务端无存档或解析失败）时保持原文本不变。
     * 纯展示方法，不修改 ServerConfig 与数据库。
     */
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

    /**
     * 依据 ServerConfig 的登录状态刷新顶部状态文本。
     * 只读状态，不发起网络请求，也不修改凭据。
     */
    private void refreshUiState() {
        if (serverConfig.isLoggedIn()) {
            tvAuthStatus.setText("当前状态：已登录 (" + serverConfig.getUsername() + ")");
        } else {
            tvAuthStatus.setText("当前状态：未登录（游客模式）");
        }
    }
}
