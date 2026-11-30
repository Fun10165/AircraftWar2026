package edu.hitsz.aircraftwar2026.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TCP Socket client for real-time 2-player online battle (Lab 5).
 * Runs socket connect/read/write off the main thread and dispatches callbacks to Main Looper Handler.
 */
public class BattleSocketClient {

    private static final String TAG = "BattleSocketClient";

    public interface BattleEventListener {
        void onWaiting(String roomId, String message);
        void onMatchStarted(String roomId, String rivalName, String difficulty);
        void onRivalState(String rivalName, int score, int hp, int x, int y, boolean alive);
        void onRivalDead(String rivalName, int finalRivalScore);
        void onBattleGameOver(int myScore, int rivalScore, String rivalName, String result, String reason);
        void onError(String message);
    }

    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService sendExecutor = Executors.newSingleThreadExecutor();
    private final BattleEventListener listener;

    private volatile boolean closed = false;
    private Socket socket;
    private PrintWriter out;

    public BattleSocketClient(BattleEventListener listener) {
        this.listener = listener;
    }

    public void connectAndJoin(String host, int port, String playerName, String roomId, String difficulty) {
        Thread readThread = new Thread(() -> {
            try {
                socket = new Socket();
                socket.connect(new InetSocketAddress(host, port), 5000);
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

                JsonObject join = new JsonObject();
                join.addProperty("type", "JOIN");
                join.addProperty("name", playerName);
                join.addProperty("roomId", roomId != null ? roomId : "");
                join.addProperty("difficulty", difficulty != null ? difficulty : "NORMAL");
                out.println(join.toString());

                String line;
                while (!closed && (line = in.readLine()) != null) {
                    handleServerLine(line);
                }
            } catch (IOException e) {
                if (!closed) {
                    Log.e(TAG, "Socket error", e);
                    postError("对战连接中断: " + e.getMessage());
                }
            } finally {
                closeSocketOnly();
            }
        }, "BattleSocketReader");
        readThread.start();
    }

    public void sendState(int score, int hp, int x, int y, boolean alive) {
        if (closed) return;
        JsonObject msg = new JsonObject();
        msg.addProperty("type", "STATE");
        msg.addProperty("score", score);
        msg.addProperty("hp", hp);
        msg.addProperty("x", x);
        msg.addProperty("y", y);
        msg.addProperty("alive", alive);
        sendRaw(msg.toString());
    }

    public void sendDead(int finalScore) {
        if (closed) return;
        JsonObject msg = new JsonObject();
        msg.addProperty("type", "DEAD");
        msg.addProperty("score", finalScore);
        sendRaw(msg.toString());
    }

    private void sendRaw(String line) {
        sendExecutor.execute(() -> {
            if (!closed && out != null) {
                out.println(line);
            }
        });
    }

    private void handleServerLine(String line) {
        JsonObject obj;
        try {
            obj = gson.fromJson(line, JsonObject.class);
        } catch (Exception e) {
            return;
        }
        if (obj == null || !obj.has("type")) {
            return;
        }
        String type = obj.get("type").getAsString().toUpperCase();
        switch (type) {
            case "WAITING": {
                String roomId = getStr(obj, "roomId", "");
                String msg = getStr(obj, "message", "等待对手加入...");
                mainHandler.post(() -> listener.onWaiting(roomId, msg));
                break;
            }
            case "START": {
                String roomId = getStr(obj, "roomId", "");
                String rivalName = getStr(obj, "rivalName", "对手");
                String difficulty = getStr(obj, "difficulty", "NORMAL");
                mainHandler.post(() -> listener.onMatchStarted(roomId, rivalName, difficulty));
                break;
            }
            case "RIVAL_STATE": {
                String rivalName = getStr(obj, "rivalName", "对手");
                int score = getInt(obj, "score", 0);
                int hp = getInt(obj, "hp", 0);
                int x = getInt(obj, "x", 256);
                int y = getInt(obj, "y", 650);
                boolean alive = !obj.has("alive") || obj.get("alive").getAsBoolean();
                mainHandler.post(() -> listener.onRivalState(rivalName, score, hp, x, y, alive));
                break;
            }
            case "RIVAL_DEAD": {
                String rivalName = getStr(obj, "rivalName", "对手");
                int score = getInt(obj, "score", 0);
                mainHandler.post(() -> listener.onRivalDead(rivalName, score));
                break;
            }
            case "GAME_OVER": {
                int myScore = getInt(obj, "myScore", 0);
                int rivalScore = getInt(obj, "rivalScore", 0);
                String rivalName = getStr(obj, "rivalName", "对手");
                String result = getStr(obj, "result", "DRAW");
                String reason = getStr(obj, "reason", "BOTH_DEAD");
                mainHandler.post(() -> listener.onBattleGameOver(myScore, rivalScore, rivalName, result, reason));
                break;
            }
            case "ERROR": {
                postError(getStr(obj, "message", "服务端返回错误"));
                break;
            }
            default:
                break;
        }
    }

    private void postError(String msg) {
        mainHandler.post(() -> listener.onError(msg));
    }

    private static String getStr(JsonObject obj, String key, String fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : fallback;
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsInt() : fallback;
    }

    private void closeSocketOnly() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }

    public void close() {
        closed = true;
        closeSocketOnly();
        sendExecutor.shutdownNow();
    }
}
