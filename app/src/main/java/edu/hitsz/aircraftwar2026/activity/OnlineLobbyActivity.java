package edu.hitsz.aircraftwar2026.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.Difficulty;
import edu.hitsz.aircraftwar2026.network.ServerConfig;

/**
 * Lobby screen for configuring and entering 2-player real-time TCP Socket battles.
 *
 * <p>中文说明（实验五）：本页只负责收集并校验联机参数——服务端地址、Socket 端口、
 * 昵称、房间号与对战难度。参数写入 ServerConfig 与 Intent 后跳转 GameActivity，
 * 页面本身不建立网络连接，匹配、等待与对战回调全部在 GameActivity 中完成。
 * 所有逻辑运行在主线程，不涉及后台线程。
 */
public class OnlineLobbyActivity extends AppCompatActivity {

    // ServerConfig 提供已保存的服务端地址、Socket 端口、登录昵称与音乐开关，作为输入框初值。
    private ServerConfig serverConfig;
    private EditText etHost;
    private EditText etSocketPort;
    private EditText etPlayerName;
    private EditText etRoomId;
    private RadioGroup rgDiff;

    /**
     * 绑定布局控件，并用 ServerConfig 中的持久化值预填输入框。
     *
     * <p>前置条件：布局 activity_online_lobby 包含本类引用的控件 id。
     * 后置条件：地址、端口、昵称已有初值；返回与开始匹配按钮已绑定监听器。
     * 昵称优先取登录账号名，未登录时显示默认昵称，避免空输入框。
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_online_lobby);

        serverConfig = new ServerConfig(this);

        etHost = findViewById(R.id.et_server_host);
        etSocketPort = findViewById(R.id.et_socket_port);
        etPlayerName = findViewById(R.id.et_player_name);
        etRoomId = findViewById(R.id.et_room_id);
        rgDiff = findViewById(R.id.rg_online_diff);

        etHost.setText(serverConfig.getHost());
        etSocketPort.setText(String.valueOf(serverConfig.getSocketPort()));
        etPlayerName.setText(serverConfig.isLoggedIn() ? serverConfig.getUsername() : "孙昊");

        findViewById(R.id.btn_lobby_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_start_match).setOnClickListener(v -> startOnlineBattle());
    }

    /**
     * 校验并组装联机参数，然后启动 GameActivity。
     *
     * <p>兜底规则：服务端地址为空时使用 ServerConfig.DEFAULT_HOST；端口不是整数时使用
     * ServerConfig.DEFAULT_SOCKET_PORT；昵称为空时提示并终止本次跳转；房间号留空表示
     * 交给服务端快速匹配；难度默认 NORMAL。
     *
     * <p>副作用一：把 Socket 端点写回 ServerConfig，HTTP 端口保持不变，避免联机配置
     * 覆盖掉账号页设置的云接口地址。副作用二：通过 EXTRA_ONLINE_MODE 等 extra 把参数
     * 交给 GameActivity；缺省字段由 GameActivity 自行兜底。
     *
     * <p>本方法不等待服务器响应，匹配结果由 GameActivity 的 BattleEventListener 返回。
     */
    private void startOnlineBattle() {
        String host = etHost.getText().toString().trim();
        if (host.isEmpty()) {
            host = ServerConfig.DEFAULT_HOST;
        }
        int port = ServerConfig.DEFAULT_SOCKET_PORT;
        try {
            port = Integer.parseInt(etSocketPort.getText().toString().trim());
        } catch (NumberFormatException ignored) {
        }
        String playerName = etPlayerName.getText().toString().trim();
        if (playerName.isEmpty()) {
            Toast.makeText(this, "请输入对战昵称", Toast.LENGTH_SHORT).show();
            return;
        }
        String roomId = etRoomId.getText().toString().trim();

        Difficulty diff = Difficulty.NORMAL;
        int checkedId = rgDiff.getCheckedRadioButtonId();
        if (checkedId == R.id.rb_online_easy) {
            diff = Difficulty.EASY;
        } else if (checkedId == R.id.rb_online_hard) {
            diff = Difficulty.HARD;
        }

        // 只更新 Socket 端点；HTTP 端口沿用账号页的值，两份配置互不覆盖。
        serverConfig.saveServer(host, serverConfig.getHttpPort(), port);

        // extra 与 GameActivity 的 EXTRA_* 常量一一对应，是两页之间唯一的参数契约。
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, diff.getCode());
        intent.putExtra(GameActivity.EXTRA_MUSIC_ENABLED, serverConfig.isMusicEnabled());
        intent.putExtra(GameActivity.EXTRA_ONLINE_MODE, true);
        intent.putExtra(GameActivity.EXTRA_SERVER_HOST, host);
        intent.putExtra(GameActivity.EXTRA_SERVER_PORT, port);
        intent.putExtra(GameActivity.EXTRA_PLAYER_NAME, playerName);
        intent.putExtra(GameActivity.EXTRA_ROOM_ID, roomId);
        startActivity(intent);
    }
}
