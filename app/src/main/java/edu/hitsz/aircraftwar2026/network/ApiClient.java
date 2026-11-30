package edu.hitsz.aircraftwar2026.network;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import edu.hitsz.aircraftwar2026.application.DailyChallengeConfig;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * OkHttp + Gson asynchronous REST client for:
 * 1) Account register/login & Cloud Save
 * 2) Cloud Leaderboard (POST/GET /api/ranks)
 * 3) Daily Challenge & Announcement (GET /api/daily)
 */
public class ApiClient {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .build();

    private final Gson gson = new Gson();
    private final ServerConfig config;

    public interface ApiCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public static class CloudSaveDto {
        public String username;
        public int bestEasy;
        public int bestNormal;
        public int bestHard;
        public String preferredDifficulty = "NORMAL";
        public boolean musicEnabled = true;
        public int totalGames;
        public String updatedAt;
    }

    public static class AuthResponse {
        public boolean ok;
        public String message;
        public String username;
        public String token;
        public CloudSaveDto save;
    }

    public static class CloudRankItem {
        public long id;
        public String name;
        public int score;
        public String difficulty;
        public int survivalSeconds;
        public String recordTime;
    }

    public ApiClient(ServerConfig config) {
        this.config = config;
    }

    public void register(String username, String password, ApiCallback<AuthResponse> cb) {
        JsonObject body = new JsonObject();
        body.addProperty("username", username);
        body.addProperty("password", password);
        postJson("/api/auth/register", body.toString(), null, AuthResponse.class, cb);
    }

    public void login(String username, String password, ApiCallback<AuthResponse> cb) {
        JsonObject body = new JsonObject();
        body.addProperty("username", username);
        body.addProperty("password", password);
        postJson("/api/auth/login", body.toString(), null, AuthResponse.class, cb);
    }

    public void fetchCloudSave(ApiCallback<CloudSaveDto> cb) {
        getJson("/api/cloud/save", config.getToken(), CloudSaveDto.class, cb);
    }

    public void uploadCloudSave(CloudSaveDto save, ApiCallback<CloudSaveDto> cb) {
        postJson("/api/cloud/save", gson.toJson(save), config.getToken(), CloudSaveDto.class, cb);
    }

    public void uploadRank(String name, int score, String difficulty, int survivalSeconds, ApiCallback<String> cb) {
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        body.addProperty("score", score);
        body.addProperty("difficulty", difficulty);
        body.addProperty("survivalSeconds", survivalSeconds);
        Request req = new Request.Builder()
                .url(config.getHttpBaseUrl() + "/api/ranks")
                .post(RequestBody.create(body.toString(), JSON))
                .build();
        HTTP.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (cb != null) cb.onError(e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (Response r = response) {
                    String respStr = r.body() != null ? r.body().string() : "";
                    if (r.isSuccessful()) {
                        if (cb != null) cb.onSuccess(respStr);
                    } else {
                        if (cb != null) cb.onError("HTTP " + r.code() + ": " + respStr);
                    }
                }
            }
        });
    }

    public void fetchCloudRanks(String difficulty, ApiCallback<List<CloudRankItem>> cb) {
        String url = config.getHttpBaseUrl() + "/api/ranks?difficulty=" + difficulty + "&limit=30";
        Request req = new Request.Builder().url(url).get().build();
        HTTP.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (cb != null) cb.onError("连接服务端失败: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (Response r = response) {
                    String json = r.body() != null ? r.body().string() : "[]";
                    if (!r.isSuccessful()) {
                        if (cb != null) cb.onError("HTTP " + r.code());
                        return;
                    }
                    Type listType = new TypeToken<List<CloudRankItem>>() {}.getType();
                    List<CloudRankItem> items = gson.fromJson(json, listType);
                    if (cb != null) cb.onSuccess(items);
                } catch (Exception e) {
                    if (cb != null) cb.onError("解析排行榜失败: " + e.getMessage());
                }
            }
        });
    }

    public void fetchDailyChallenge(ApiCallback<DailyChallengeConfig> cb) {
        getJson("/api/daily", null, DailyChallengeConfig.class, cb);
    }

    private <T> void getJson(String path, String bearerToken, Class<T> clazz, ApiCallback<T> cb) {
        Request.Builder builder = new Request.Builder().url(config.getHttpBaseUrl() + path).get();
        if (bearerToken != null && !bearerToken.isEmpty()) {
            builder.header("Authorization", "Bearer " + bearerToken);
        }
        HTTP.newCall(builder.build()).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (cb != null) cb.onError("网络不可达: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (Response r = response) {
                    String text = r.body() != null ? r.body().string() : "";
                    if (!r.isSuccessful()) {
                        if (cb != null) cb.onError("请求失败 (" + r.code() + "): " + text);
                        return;
                    }
                    T parsed = gson.fromJson(text, clazz);
                    if (cb != null) cb.onSuccess(parsed);
                } catch (Exception e) {
                    if (cb != null) cb.onError("数据解析失败: " + e.getMessage());
                }
            }
        });
    }

    private <T> void postJson(String path, String jsonBody, String bearerToken, Class<T> clazz, ApiCallback<T> cb) {
        Request.Builder builder = new Request.Builder()
                .url(config.getHttpBaseUrl() + path)
                .post(RequestBody.create(jsonBody, JSON));
        if (bearerToken != null && !bearerToken.isEmpty()) {
            builder.header("Authorization", "Bearer " + bearerToken);
        }
        HTTP.newCall(builder.build()).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (cb != null) cb.onError("连接服务器失败: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (Response r = response) {
                    String text = r.body() != null ? r.body().string() : "";
                    T parsed = null;
                    try {
                        parsed = gson.fromJson(text, clazz);
                    } catch (Exception ignored) {
                    }
                    if (r.isSuccessful() && parsed != null) {
                        if (cb != null) cb.onSuccess(parsed);
                    } else if (parsed instanceof AuthResponse && ((AuthResponse) parsed).message != null) {
                        if (cb != null) cb.onError(((AuthResponse) parsed).message);
                    } else {
                        if (cb != null) cb.onError("HTTP " + r.code() + ": " + text);
                    }
                }
            }
        });
    }
}
