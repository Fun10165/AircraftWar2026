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

import java.time.LocalDateTime;
import java.util.List;

/**
 * Leaderboard page displaying records via ListView + RankAdapter backed by SqliteScoreDao.
 */
public class RankActivity extends AppCompatActivity {

    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    private ScoreDao scoreDao;
    private RankAdapter adapter;
    private Difficulty currentDifficulty = Difficulty.EASY;

    private Button btnTabEasy;
    private Button btnTabNormal;
    private Button btnTabHard;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);

        scoreDao = new SqliteScoreDao(this);
        String diffCode = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (diffCode != null) {
            currentDifficulty = Difficulty.fromCode(diffCode);
        }

        btnTabEasy = findViewById(R.id.btn_tab_easy);
        btnTabNormal = findViewById(R.id.btn_tab_normal);
        btnTabHard = findViewById(R.id.btn_tab_hard);
        tvStatus = findViewById(R.id.tv_rank_status);
        ListView lvRank = findViewById(R.id.lv_rank);

        adapter = new RankAdapter(this, null, (position, record) ->
                new AlertDialog.Builder(this)
                        .setTitle("删除记录")
                        .setMessage("确认删除 " + record.getPlayerName() + " (" + record.getScore() + "分) 吗？")
                        .setPositiveButton("删除", (d, w) -> {
                            scoreDao.deleteScore(currentDifficulty, position);
                            refreshLocalList();
                        })
                        .setNegativeButton("取消", null)
                        .show());
        lvRank.setAdapter(adapter);

        findViewById(R.id.btn_rank_back).setOnClickListener(v -> finish());
        btnTabEasy.setOnClickListener(v -> switchDifficulty(Difficulty.EASY));
        btnTabNormal.setOnClickListener(v -> switchDifficulty(Difficulty.NORMAL));
        btnTabHard.setOnClickListener(v -> switchDifficulty(Difficulty.HARD));
        findViewById(R.id.btn_add_record).setOnClickListener(v -> showAddRecordDialog());

        switchDifficulty(currentDifficulty);
    }

    private void switchDifficulty(Difficulty diff) {
        currentDifficulty = diff;
        int active = ContextCompat.getColor(this, R.color.space_accent);
        int idle = ContextCompat.getColor(this, R.color.space_card);
        btnTabEasy.setBackgroundColor(diff == Difficulty.EASY ? active : idle);
        btnTabNormal.setBackgroundColor(diff == Difficulty.NORMAL ? active : idle);
        btnTabHard.setBackgroundColor(diff == Difficulty.HARD ? active : idle);
        refreshLocalList();
    }

    private void refreshLocalList() {
        List<ScoreRecord> scores = scoreDao.getAllScores(currentDifficulty);
        adapter.setData(scores, true);
        tvStatus.setText("本地 SQLite (" + currentDifficulty.getDisplayName() + ") · 共 " + scores.size() + " 条记录");
    }

    private void showAddRecordDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 8);

        EditText etName = new EditText(this);
        etName.setHint("玩家姓名");
        box.addView(etName);

        EditText etScore = new EditText(this);
        etScore.setHint("得分（整数）");
        etScore.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(etScore);

        new AlertDialog.Builder(this)
                .setTitle("添加本地排行记录（" + currentDifficulty.getDisplayName() + "）")
                .setView(box)
                .setPositiveButton("保存", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    int score = 0;
                    try {
                        score = Integer.parseInt(etScore.getText().toString().trim());
                    } catch (NumberFormatException ignored) {
                    }
                    scoreDao.addScore(currentDifficulty, new ScoreRecord(name, score, LocalDateTime.now()));
                    refreshLocalList();
                    Toast.makeText(this, "已写入 SQLite 数据库", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
