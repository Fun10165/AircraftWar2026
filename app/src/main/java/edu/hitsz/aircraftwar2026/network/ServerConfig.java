package edu.hitsz.aircraftwar2026.network;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persists server connection parameters, user session token, and preferences in SharedPreferences.
 */
public class ServerConfig {

    private static final String PREF_NAME = "aircraftwar2026_prefs";
    private static final String KEY_HOST = "server_host";
    private static final String KEY_HTTP_PORT = "http_port";
    private static final String KEY_SOCKET_PORT = "socket_port";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_MUSIC = "music_enabled";
    private static final String KEY_TOTAL_GAMES = "total_games";

    public static final String DEFAULT_HOST = "10.0.2.2";
    public static final int DEFAULT_HTTP_PORT = 8080;
    public static final int DEFAULT_SOCKET_PORT = 8888;

    private final SharedPreferences prefs;

    public ServerConfig(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getHost() {
        return prefs.getString(KEY_HOST, DEFAULT_HOST);
    }

    public int getHttpPort() {
        return prefs.getInt(KEY_HTTP_PORT, DEFAULT_HTTP_PORT);
    }

    public int getSocketPort() {
        return prefs.getInt(KEY_SOCKET_PORT, DEFAULT_SOCKET_PORT);
    }

    public String getHttpBaseUrl() {
        return "http://" + getHost() + ":" + getHttpPort();
    }

    public void saveServer(String host, int httpPort, int socketPort) {
        String cleanHost = (host == null || host.trim().isEmpty()) ? DEFAULT_HOST : host.trim();
        prefs.edit()
                .putString(KEY_HOST, cleanHost)
                .putInt(KEY_HTTP_PORT, httpPort > 0 ? httpPort : DEFAULT_HTTP_PORT)
                .putInt(KEY_SOCKET_PORT, socketPort > 0 ? socketPort : DEFAULT_SOCKET_PORT)
                .apply();
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, "");
    }

    public boolean isLoggedIn() {
        return !getUsername().isEmpty() && !getToken().isEmpty();
    }

    public void saveAuth(String username, String token) {
        prefs.edit()
                .putString(KEY_USERNAME, username != null ? username : "")
                .putString(KEY_TOKEN, token != null ? token : "")
                .apply();
    }

    public void clearAuth() {
        prefs.edit().remove(KEY_USERNAME).remove(KEY_TOKEN).apply();
    }

    public boolean isMusicEnabled() {
        return prefs.getBoolean(KEY_MUSIC, true);
    }

    public void setMusicEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MUSIC, enabled).apply();
    }

    public int incrementTotalGames() {
        int next = prefs.getInt(KEY_TOTAL_GAMES, 0) + 1;
        prefs.edit().putInt(KEY_TOTAL_GAMES, next).apply();
        return next;
    }

    public int getTotalGames() {
        return prefs.getInt(KEY_TOTAL_GAMES, 0);
    }

    public void setTotalGames(int count) {
        prefs.edit().putInt(KEY_TOTAL_GAMES, Math.max(0, count)).apply();
    }
}
