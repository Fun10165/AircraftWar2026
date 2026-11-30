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
 */
public class OnlineLobbyActivity extends AppCompatActivity {

    private ServerConfig serverConfig;
    private EditText etHost;
    private EditText etSocketPort;
    private EditText etPlayerName;
    private EditText etRoomId;
    private RadioGroup rgDiff;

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

        serverConfig.saveServer(host, serverConfig.getHttpPort(), port);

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
