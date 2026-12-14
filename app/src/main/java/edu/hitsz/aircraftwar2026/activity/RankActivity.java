package edu.hitsz.aircraftwar2026.activity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.dao.ScoreDao;
import edu.hitsz.aircraftwar2026.dao.ScoreRecord;
import edu.hitsz.aircraftwar2026.dao.SqliteScoreDao;
import edu.hitsz.aircraftwar2026.network.ApiClient;
import edu.hitsz.aircraftwar2026.network.ServerConfig;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Leaderboard page supporting both:
 * 1) Local SQLite persistence (Lab 4: ScoreDao + ListView + BaseAdapter + delete/add)
 * 2) Cloud Global Leaderboard via OkHttp REST /api/ranks (Lab 5)
 *
 * <p>中文说明（实验五）：页面有两种互斥数据源，由 cloudMode 区分。
 * 本地模式走 SqliteScoreDao，可按难度增删记录；云端模式走 ApiClient 的 /api/ranks，
 * 列表只读，新增入口变成“上传测试成绩”。
 * 切换数据源或切换难度都会调用 refreshCurrentView 重新加载；云端回调不在主线程，
 * 列表与状态文本的更新都切回主线程执行。
 */
public class RankActivity extends AppCompatActivity {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    private ScoreDao scoreDao;
    private ApiClient apiClient;
    private ServerConfig serverConfig;
    private RankAdapter adapter;

    private Difficulty currentDifficulty = Difficulty.EASY;
    // 当前数据源：false = 本地 SQLite，true = 云端全服榜。
    private boolean cloudMode = false;

    private Button btnSourceLocal;
    private Button btnSourceCloud;
    private Button btnTabEasy;
    private Button btnTabNormal;
    private Button btnTabHard;
    private Button btnAddRecord;
    private TextView tvStatus;

    /**
     * 绑定控件并初始化数据源：本地 DAO、云端客户端与统一适配器。
     *
     * <p>实验五改动：新增本地/云端数据源按钮与 cloudMode；删除回调在云端模式直接忽略；
     * 启动时由 refreshCurrentView 按默认的本地模式加载当前难度。
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);

        scoreDao = new SqliteScoreDao(this);
        serverConfig = new ServerConfig(this);
        apiClient = new ApiClient(serverConfig);

        String diffCode = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (diffCode != null) {
            currentDifficulty = Difficulty.fromCode(diffCode);
        }

        btnSourceLocal = findViewById(R.id.btn_source_local);
        btnSourceCloud = findViewById(R.id.btn_source_cloud);
        btnTabEasy = findViewById(R.id.btn_tab_easy);
        btnTabNormal = findViewById(R.id.btn_tab_normal);
        btnTabHard = findViewById(R.id.btn_tab_hard);
        btnAddRecord = findViewById(R.id.btn_add_record);
        tvStatus = findViewById(R.id.tv_rank_status);
        ListView lvRank = findViewById(R.id.lv_rank);

        adapter = new RankAdapter(this, null, (position, record) -> {
            // 云端列表在本页只读：删除只支持本地 SQLite 记录，云端模式的删除回调直接忽略。
            if (cloudMode) {
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle("删除记录")
                    .setMessage("确认删除 " + record.getPlayerName() + " (" + record.getScore() + "分) 吗？")
                    .setPositiveButton("删除", (d, w) -> {
                        scoreDao.deleteScore(currentDifficulty, position);
                        refreshCurrentView();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
        lvRank.setAdapter(adapter);

        findViewById(R.id.btn_rank_back).setOnClickListener(v -> finish());
        // 数据源切换只改标记，随后统一交给 refreshCurrentView 重新加载列表。
        btnSourceLocal.setOnClickListener(v -> {
            cloudMode = false;
            updateTabStyles();
            refreshCurrentView();
        });
        btnSourceCloud.setOnClickListener(v -> {
            cloudMode = true;
            updateTabStyles();
            refreshCurrentView();
        });

        btnTabEasy.setOnClickListener(v -> switchDifficulty(Difficulty.EASY));
        btnTabNormal.setOnClickListener(v -> switchDifficulty(Difficulty.NORMAL));
        btnTabHard.setOnClickListener(v -> switchDifficulty(Difficulty.HARD));
        btnAddRecord.setOnClickListener(v -> showAddRecordDialog());

        updateTabStyles();
        refreshCurrentView();
    }

    private void switchDifficulty(Difficulty diff) {
        currentDifficulty = diff;
        updateTabStyles();
        refreshCurrentView();
    }

    /**
     * 按当前数据源与难度刷新按钮配色，并把新增按钮的文案在“本地记录/云端上传”之间切换。
     * 只改样式与文案，不读写数据。
     */
    private void updateTabStyles() {
        int active = ContextCompat.getColor(this, R.color.space_accent);
        int idle = ContextCompat.getColor(this, R.color.space_card);

        btnSourceLocal.setBackgroundColor(!cloudMode ? active : idle);
        btnSourceCloud.setBackgroundColor(cloudMode ? active : idle);
        btnTabEasy.setBackgroundColor(currentDifficulty == Difficulty.EASY ? active : idle);
        btnTabNormal.setBackgroundColor(currentDifficulty == Difficulty.NORMAL ? active : idle);
        btnTabHard.setBackgroundColor(currentDifficulty == Difficulty.HARD ? active : idle);
        btnAddRecord.setText(cloudMode ? "＋ 上传测试成绩到云端" : "＋ 添加本地记录");
    }

    /**
     * 按 cloudMode 重新加载列表。
     *
     * <p>本地分支同步读取 SQLite，结果允许删除；云端分支先写“正在拉取”，再异步请求。
     * 云端成功后把 CloudRankItem 映射成 ScoreRecord，在主线程刷新列表并禁用删除；
     * 失败时清空列表并在状态行显示不可达原因。
     * 云端时间解析失败时用本机当前时间占位，避免整行被丢弃。
     * 所有 adapter 与文本更新都在主线程执行。
     */
    private void refreshCurrentView() {
        if (cloudMode) {
            tvStatus.setText("正在拉取云端排行榜 (" + serverConfig.getHttpBaseUrl() + "/api/ranks)...");
            apiClient.fetchCloudRanks(currentDifficulty.getCode(), new ApiClient.ApiCallback<List<ApiClient.CloudRankItem>>() {
                @Override
                public void onSuccess(List<ApiClient.CloudRankItem> data) {
                    List<ScoreRecord> mapped = new ArrayList<>();
                    if (data != null) {
                        for (ApiClient.CloudRankItem item : data) {
                            LocalDateTime dt;
                            try {
                                dt = LocalDateTime.parse(item.recordTime, ScoreRecord.TIME_FORMATTER);
                            } catch (Exception e) {
                                dt = LocalDateTime.now();
                            }
                            mapped.add(new ScoreRecord(item.name, item.score, dt));
                        }
                    }
                    runOnUiThread(() -> {
                        adapter.setData(mapped, false);
                        tvStatus.setText("云端全服榜 (" + currentDifficulty.getDisplayName() + ") · 共 " + mapped.size() + " 条");
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        adapter.setData(new ArrayList<>(), false);
                        tvStatus.setText("云端排行榜不可达：" + message);
                    });
                }
            });
        } else {
            List<ScoreRecord> scores = scoreDao.getAllScores(currentDifficulty);
            adapter.setData(scores, true);
            tvStatus.setText("本地 SQLite (" + currentDifficulty.getDisplayName() + ") · 共 " + scores.size() + " 条记录");
        }
    }

    /**
     * 新增记录对话框：本地模式直接写 SQLite，云端模式调用 uploadRank 上传。
     *
     * <p>已登录时预填账号名；名字为空回退 Player，得分非法按 0 处理。
     * 云端上传的存活时长固定填 60 秒占位，仅用于补齐服务端字段。
     * 本地写入同步完成并立即刷新；云端刷新发生在上传成功回调里。
     * 上传接口不携带令牌，客户端不要求登录即可提交成绩。
     */
    private void showAddRecordDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 8);

        EditText etName = new EditText(this);
        etName.setHint("玩家姓名");
        if (serverConfig.isLoggedIn()) {
            etName.setText(serverConfig.getUsername());
        }
        box.addView(etName);

        EditText etScore = new EditText(this);
        etScore.setHint("得分（整数）");
        etScore.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(etScore);

        new AlertDialog.Builder(this)
                .setTitle((cloudMode ? "上传云端成绩" : "添加本地记录") + "（" + currentDifficulty.getDisplayName() + "）")
                .setView(box)
                .setPositiveButton("确定", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) name = "Player";
                    int score = 0;
                    try {
                        score = Integer.parseInt(etScore.getText().toString().trim());
                    } catch (NumberFormatException ignored) {
                    }
                    if (cloudMode) {
                        apiClient.uploadRank(name, score, currentDifficulty.getCode(), 60, new ApiClient.ApiCallback<String>() {
                            @Override
                            public void onSuccess(String data) {
                                runOnUiThread(() -> {
                                    Toast.makeText(RankActivity.this, "已上传至云端排行榜", Toast.LENGTH_SHORT).show();
                                    refreshCurrentView();
                                });
                            }

                            @Override
                            public void onError(String message) {
                                runOnUiThread(() -> Toast.makeText(RankActivity.this, "上传失败: " + message, Toast.LENGTH_LONG).show());
                            }
                        });
                    } else {
                        scoreDao.addScore(currentDifficulty, new ScoreRecord(name, score, LocalDateTime.now()));
                        refreshCurrentView();
                        Toast.makeText(this, "已写入 SQLite 数据库", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
