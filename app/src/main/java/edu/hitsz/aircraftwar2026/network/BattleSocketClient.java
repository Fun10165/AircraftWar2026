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
 *
 * <p>中文说明：客户端负责一条对战连接的完整生命周期。{@link #connectAndJoin} 在独立线程
 * 建立 TCP 连接并写出 JOIN，随后阻塞读取；双方都用 UTF-8 编码、以换行符分隔的 JSON 报文，
 * 一行是一个完整对象，因此报文内容里不能出现裸换行。
 *
 * <p>线程边界：连接与读取在名为 BattleSocketReader 的线程；发送任务串行提交到单线程池，
 * 不阻塞调用方；{@link BattleEventListener} 的所有回调都经主线程 Handler 投递到 Android
 * 主线程，可以直接更新 UI。
 *
 * <p>生命周期：一个实例只调用一次 connectAndJoin；结束对战或页面销毁时必须调用 close()，
 * 否则读线程可能一直阻塞，连接也不会释放。close() 会丢弃之后的 sendState/sendDead，
 * 并让读线程不再上报断线错误；若连接线程还没完成握手，它可能仍写出 JOIN 后随即关闭。
 */
public class BattleSocketClient {

    /** 日志标签，仅在读线程记录连接异常。 */
    private static final String TAG = "BattleSocketClient";

    /**
     * 对战事件回调，全部在主线程触发。事件顺序由服务端报文决定，客户端不重排；
     * 典型顺序是 WAITING → START → 若干 RIVAL_STATE 或 RIVAL_DEAD → GAME_OVER；
     * ERROR 用于服务端拒绝加入房间（如房间已满）等场景，通常出现在开局之前。
     * 字段缺失时使用解析时给定的默认值，不会传 null 字符串。
     */
    public interface BattleEventListener {
        /** 已进入房间但对手未到；roomId 是实际房间号，message 可直接展示。 */
        void onWaiting(String roomId, String message);

        /** 对手已匹配，可以开始对局；difficulty 是服务端房间难度代码。 */
        void onMatchStarted(String roomId, String rivalName, String difficulty);

        /** 收到对手最新状态；坐标、血量与存活标记来自对手上报值。 */
        void onRivalState(String rivalName, int score, int hp, int x, int y, boolean alive);

        /** 对手阵亡；finalRivalScore 是对手最终得分。 */
        void onRivalDead(String rivalName, int finalRivalScore);

        /**
         * 服务端判定本局结束。
         * result 取 WIN、LOSE 或 DRAW；reason 取 BOTH_DEAD（双方阵亡结算）或
         * DISCONNECT（一方断线导致结算）。
         */
        void onBattleGameOver(int myScore, int rivalScore, String rivalName, String result, String reason);

        /** 连接中断或服务端返回 ERROR；message 可直接展示，客户端不会自动重连。 */
        void onError(String message);
    }

    /** 逐行解析服务端 JSON；未知字段忽略。 */
    private final Gson gson = new Gson();
    /** 主线程 Handler，把读线程产生的事件切回 Android 主线程。 */
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    /** 单线程池保证 sendState/sendDead 的写入顺序与调用顺序一致。 */
    private final ExecutorService sendExecutor = Executors.newSingleThreadExecutor();
    /** 事件接收方；构造后由本类持有，close() 不会置空。 */
    private final BattleEventListener listener;

    /** 关闭标记：close() 置 true 后读线程不再上报断线错误，新的发送任务直接丢弃。 */
    private volatile boolean closed = false;
    /** 当前连接，由读线程在连接流程中创建并赋值；调用 connectAndJoin 之前为 null，关闭后引用保留。 */
    private Socket socket;
    /** 连接成功后创建的自动 flush 写入器；尚未连接时为 null，发送任务会静默跳过。 */
    private PrintWriter out;

    /**
     * @param listener 事件接收方，必须非 null；本类只持有引用，不管理其生命周期
     */
    public BattleSocketClient(BattleEventListener listener) {
        this.listener = listener;
    }

    /**
     * 建立 TCP 连接、发送 JOIN 并启动读线程。
     *
     * <p>JOIN 报文（UTF-8 一行）：
     * {"type":"JOIN","name":...,"roomId":...,"difficulty":...}。
     * roomId 为 null 时发空串，空串表示快速匹配，非空表示加入指定房间；
     * difficulty 为 null 时发 NORMAL。玩家名按原样发送，服务端再决定空名时的默认值。
     *
     * <p>本方法立即返回，连接结果通过监听器回调体现。连接超时 5 秒；读循环没有读超时，
     * 会一直阻塞到对端关闭、读取出错或 close()。
     * <p>连接或读取抛出 IOException 时，若尚未 close()，会记录日志并回调
     * onError("对战连接中断: ...")，随后关闭 socket；对端正常关闭（readLine 返回 null）
     * 则静默结束，不回调 onError。任何情况下读线程退出前都会关闭 socket，且不会自动重连。
     * <p>前置条件：每个实例只调用一次，listener 非 null。重复调用会覆盖 socket/out，
     * 并再启动一个读线程，旧连接不会被主动关闭。
     */
    public void connectAndJoin(String host, int port, String playerName, String roomId, String difficulty) {
        Thread readThread = new Thread(() -> {
            try {
                // 连接与流初始化都在本线程完成；5000 毫秒是连接超时，不是读超时。
                socket = new Socket();
                socket.connect(new InetSocketAddress(host, port), 5000);
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

                // JOIN 是握手报文，服务端据此分配/加入房间；roomId 空串表示快速匹配。
                JsonObject join = new JsonObject();
                join.addProperty("type", "JOIN");
                join.addProperty("name", playerName);
                join.addProperty("roomId", roomId != null ? roomId : "");
                join.addProperty("difficulty", difficulty != null ? difficulty : "NORMAL");
                out.println(join.toString());

                // 以换行分帧读取；close() 关闭 socket 会让阻塞中的 readLine 退出。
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

    /**
     * 上报本地玩家当前状态。
     *
     * <p>报文：{"type":"STATE","score":...,"hp":...,"x":...,"y":...,"alive":...}，
     * 字段名与服务端保存的玩家状态字段一致；调用频率由上层决定。
     * <p>已 close() 时直接丢弃；连接尚未完成（out 为 null）时发送任务也会静默跳过，
     * 不排队补发。实际写入在 sendExecutor 单线程执行，多次调用保持提交顺序。
     */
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

    /**
     * 上报本地玩家阵亡。
     *
     * <p>报文：{"type":"DEAD","score":finalScore}；服务端据此把该玩家标记为阵亡，
     * 并在双方都阵亡时结算 GAME_OVER。
     * <p>与 sendState 一样，关闭或尚未连接时会被丢弃。
     */
    public void sendDead(int finalScore) {
        if (closed) return;
        JsonObject msg = new JsonObject();
        msg.addProperty("type", "DEAD");
        msg.addProperty("score", finalScore);
        sendRaw(msg.toString());
    }

    /**
     * 把一行 JSON 提交到发送队列，不等待写入结果，也不检查 PrintWriter 的 IO 错误。
     * 单线程池保证报文顺序与调用顺序一致；close() 会 shutdownNow 丢弃尚未执行的任务。
     * 读线程因对端关闭而结束后，closed 仍为 false、out 仍非 null，后续写入会被
     * PrintWriter 静默吞掉；需要停止发送时应主动调用 close()。
     */
    private void sendRaw(String line) {
        sendExecutor.execute(() -> {
            if (!closed && out != null) {
                out.println(line);
            }
        });
    }

    /**
     * 在读线程解析一行服务端报文并投递事件。
     *
     * <p>识别的类型（大小写不敏感）：WAITING、START、RIVAL_STATE、RIVAL_DEAD、GAME_OVER、
     * ERROR。其余类型、空报文、非 JSON 对象、缺少 type 的报文一律静默忽略。
     * 字符串与整数字段缺失或显式 null 时使用下面各分支的默认值；alive 只判断字段是否存在，
     * 显式 null 会在 getAsBoolean() 处抛异常并终止读线程。所有监听器调用都经
     * mainHandler.post 切到主线程，本方法不直接触碰 UI。
     */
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
                // 服务端在快速匹配或指定房间创建成功、等待第二名玩家时下发。
                String roomId = getStr(obj, "roomId", "");
                String msg = getStr(obj, "message", "等待对手加入...");
                mainHandler.post(() -> listener.onWaiting(roomId, msg));
                break;
            }
            case "START": {
                // 服务端还会下发 playerId 与共享随机种子 seed，本客户端不使用这两个字段。
                String roomId = getStr(obj, "roomId", "");
                String rivalName = getStr(obj, "rivalName", "对手");
                String difficulty = getStr(obj, "difficulty", "NORMAL");
                mainHandler.post(() -> listener.onMatchStarted(roomId, rivalName, difficulty));
                break;
            }
            case "RIVAL_STATE": {
                // 服务端转发对手上报的 STATE；alive 缺省视为存活，坐标缺省用服务端初始位置。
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
                // 对手上报阵亡或因断线被服务端判定出局时下发。
                String rivalName = getStr(obj, "rivalName", "对手");
                int score = getInt(obj, "score", 0);
                mainHandler.post(() -> listener.onRivalDead(rivalName, score));
                break;
            }
            case "GAME_OVER": {
                // 服务端已算好双方得分与胜负；roomId 本方法不读取。
                int myScore = getInt(obj, "myScore", 0);
                int rivalScore = getInt(obj, "rivalScore", 0);
                String rivalName = getStr(obj, "rivalName", "对手");
                String result = getStr(obj, "result", "DRAW");
                String reason = getStr(obj, "reason", "BOTH_DEAD");
                mainHandler.post(() -> listener.onBattleGameOver(myScore, rivalScore, rivalName, result, reason));
                break;
            }
            case "ERROR": {
                // 例如房间已满或已结束；作为连接级错误直接上报，不关闭 socket。
                postError(getStr(obj, "message", "服务端返回错误"));
                break;
            }
            default:
                break;
        }
    }

    /** 从读线程把错误文本投递到主线程；本方法不检查 closed，由调用方决定是否上报。 */
    private void postError(String msg) {
        mainHandler.post(() -> listener.onError(msg));
    }

    /** 读取字符串字段；字段缺失或显式 null 时返回 fallback，不会返回 null。 */
    private static String getStr(JsonObject obj, String key, String fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : fallback;
    }

    /**
     * 读取整数字段；字段缺失或显式 null 时返回 fallback。
     * 字段存在但不是数字时 Gson 会抛异常，本方法不捕获，异常会终止读线程。
     */
    private static int getInt(JsonObject obj, String key, int fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsInt() : fallback;
    }

    /** 幂等关闭底层 socket 并吞掉 IOException；不修改 closed，也不关闭发送线程池。 */
    private void closeSocketOnly() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }

    /**
     * 永久关闭本客户端。
     *
     * <p>依次置 closed、关闭 socket 让阻塞中的 readLine 返回、shutdownNow 丢弃未执行的发送任务。
     * 可重复调用。关闭后读线程即使捕获到 IOException 也不会再回调 onError；但已经投递到
     * 主线程、尚未执行的事件仍会送达监听器，调用方需自行判断页面是否已销毁。
     */
    public void close() {
        closed = true;
        closeSocketOnly();
        sendExecutor.shutdownNow();
    }
}
