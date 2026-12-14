package edu.hitsz.aircraftwar2026.network;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persists server connection parameters, user session token, and preferences in SharedPreferences.
 *
 * <p>中文说明：集中管理 SharedPreferences（文件名 aircraftwar2026_prefs，MODE_PRIVATE）中的
 * 服务端地址、HTTP/Socket 端口、登录用户名与令牌，以及音乐开关和累计局数。构造时取
 * applicationContext，整个进程共享同一份配置，不会持有 Activity。
 *
 * <p>读写契约：所有写入都走 apply()，内存中的值立即对后续读取可见，磁盘异步落盘；
 * 读取不会返回 null 字符串。游客模式不写用户名与令牌，此时两个 getter 都返回空串，
 * {@link #isLoggedIn()} 返回 false。登录状态只由该方法判定，它不校验令牌是否过期，
 * 也不访问网络；令牌失效由服务端返回 401，调用方需要自行 {@link #clearAuth()}。
 */
public class ServerConfig {

    /** SharedPreferences 文件名，存放在应用私有目录。 */
    private static final String PREF_NAME = "aircraftwar2026_prefs";
    /** 服务端主机名或 IP，不含 http:// 前缀。 */
    private static final String KEY_HOST = "server_host";
    /** HTTP API 端口。 */
    private static final String KEY_HTTP_PORT = "http_port";
    /** 联机对战 TCP 端口。 */
    private static final String KEY_SOCKET_PORT = "socket_port";
    /** 已登录用户名；游客模式下该键不存在。 */
    private static final String KEY_USERNAME = "username";
    /** 服务端签发的 Bearer 令牌；退出登录时与用户名一起删除。 */
    private static final String KEY_TOKEN = "auth_token";
    /** 背景音乐开关。 */
    private static final String KEY_MUSIC = "music_enabled";
    /** 单机累计完成局数。 */
    private static final String KEY_TOTAL_GAMES = "total_games";

    /** 默认主机：已部署的 trserver 公网 IP；模拟器与真机都可直连，应用内仍可改成局域网地址。 */
    public static final String DEFAULT_HOST = "81.71.1.121";
    /** 默认 HTTP API 端口：trserver 上 ApiHttpServer 的监听端口。 */
    public static final int DEFAULT_HTTP_PORT = 11451;
    /** 默认对战 TCP 端口：trserver 上 BattleSocketServer 的监听端口。 */
    public static final int DEFAULT_SOCKET_PORT = 11454;

    /** 应用级 SharedPreferences 句柄；键不同的读写互不影响。 */
    private final SharedPreferences prefs;

    /**
     * @param context 任意 Context，内部会转成 applicationContext，避免持有 Activity 造成泄漏
     */
    public ServerConfig(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /** 返回已保存的主机名；从未保存时返回 {@link #DEFAULT_HOST}。经 saveServer 保存时会去首尾空白。 */
    public String getHost() {
        return prefs.getString(KEY_HOST, DEFAULT_HOST);
    }

    /** 返回 HTTP API 端口；从未保存时返回 {@link #DEFAULT_HTTP_PORT}。 */
    public int getHttpPort() {
        return prefs.getInt(KEY_HTTP_PORT, DEFAULT_HTTP_PORT);
    }

    /** 返回对战 TCP 端口；从未保存时返回 {@link #DEFAULT_SOCKET_PORT}。 */
    public int getSocketPort() {
        return prefs.getInt(KEY_SOCKET_PORT, DEFAULT_SOCKET_PORT);
    }

    /**
     * 拼出 OkHttp 使用的基地址：http://&lt;host&gt;:&lt;httpPort&gt;，结尾不带斜杠。
     * 每次调用都重新读取主机与端口，保存新地址后立即生效；不校验主机格式，
     * 因此 host 必须是纯主机名或 IP，不能带 http:// 前缀。
     */
    public String getHttpBaseUrl() {
        return "http://" + getHost() + ":" + getHttpPort();
    }

    /**
     * 保存服务端连接参数。
     *
     * <p>前置条件：无。host 为 null 或空白时写入 {@link #DEFAULT_HOST}；host 会先 trim；
     * httpPort、socketPort 小于等于 0 时分别写入对应的默认端口。
     * 只写这三个键，不改动登录信息、音乐开关和累计局数。
     * <p>后置条件：后续 getHost/getHttpPort/getSocketPort/getHttpBaseUrl 立即返回新值；
     * 磁盘写入异步完成，不抛出 IO 异常。
     */
    public void saveServer(String host, int httpPort, int socketPort) {
        String cleanHost = (host == null || host.trim().isEmpty()) ? DEFAULT_HOST : host.trim();
        prefs.edit()
                .putString(KEY_HOST, cleanHost)
                .putInt(KEY_HTTP_PORT, httpPort > 0 ? httpPort : DEFAULT_HTTP_PORT)
                .putInt(KEY_SOCKET_PORT, socketPort > 0 ? socketPort : DEFAULT_SOCKET_PORT)
                .apply();
    }

    /** 返回登录用户名；未登录返回空串，不会返回 null。 */
    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    /** 返回服务端签发的 Bearer 令牌；未登录或已退出返回空串。 */
    public String getToken() {
        return prefs.getString(KEY_TOKEN, "");
    }

    /**
     * 判定是否已登录：用户名与令牌都非空。
     * 只做本地存在性检查，不验证令牌是否过期；令牌失效时本方法仍可能返回 true，
     * 直到收到服务端 401 后调用 {@link #clearAuth()}。
     */
    public boolean isLoggedIn() {
        return !getUsername().isEmpty() && !getToken().isEmpty();
    }

    /**
     * 在登录或注册成功后保存会话。
     * null 参数会写成空串；不校验内容长度，也不修改服务器地址。
     * 后置条件：isLoggedIn() 按新值立即判定，getToken() 的值可作为 Bearer 令牌使用。
     */
    public void saveAuth(String username, String token) {
        prefs.edit()
                .putString(KEY_USERNAME, username != null ? username : "")
                .putString(KEY_TOKEN, token != null ? token : "")
                .apply();
    }

    /**
     * 退出登录：只删除用户名与令牌两个键，保留服务器地址、音乐开关与累计局数。
     * 删除后 isLoggedIn() 返回 false；已经发出的网络请求不受影响。
     */
    public void clearAuth() {
        prefs.edit().remove(KEY_USERNAME).remove(KEY_TOKEN).apply();
    }

    /** 背景音乐是否开启；从未设置时默认开启。 */
    public boolean isMusicEnabled() {
        return prefs.getBoolean(KEY_MUSIC, true);
    }

    /** 持久化音乐开关；内存值立即生效，适合在主线程调用。 */
    public void setMusicEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MUSIC, enabled).apply();
    }

    /**
     * 单机累计局数加一并返回新值。
     * 读取、加一、写入不是原子操作，多线程同时调用可能丢失增量；当前只在结算流程中调用。
     * 首次调用从默认值 0 开始，返回 1。
     */
    public int incrementTotalGames() {
        int next = prefs.getInt(KEY_TOTAL_GAMES, 0) + 1;
        prefs.edit().putInt(KEY_TOTAL_GAMES, next).apply();
        return next;
    }

    /** 返回累计完成局数；从未记录时为 0。 */
    public int getTotalGames() {
        return prefs.getInt(KEY_TOTAL_GAMES, 0);
    }

    /** 覆盖累计局数，负数按 0 保存；用于云端存档同步后回填本地。 */
    public void setTotalGames(int count) {
        prefs.edit().putInt(KEY_TOTAL_GAMES, Math.max(0, count)).apply();
    }
}
