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
 *
 * <p>中文说明：封装实验五客户端与 HTTP 服务端之间的全部 REST 调用，包含账号注册/登录、
 * 云存档、云端排行榜与每日挑战。请求基地址在每次调用时由
 * {@link ServerConfig#getHttpBaseUrl()} 现取，修改服务器地址或端口后不需要重建本类实例。
 * 服务端的 GET /api/health 没有被本类封装，客户端没有健康检查入口，连通性只能由实际
 * 业务请求的成功或失败判断。
 *
 * <p>线程契约：所有公开方法都立即返回，不阻塞调用方；网络 IO 与 JSON 解析在 OkHttp
 * 工作线程执行，{@link ApiCallback} 的两个回调也在该工作线程触发。修改 View、弹 Toast
 * 等 UI 操作必须由调用方自行切回主线程。{@code cb} 实参允许传 {@code null}，表示请求照常
 * 发出但丢弃结果。失败通过 {@code onError(String)} 报告，文本已按入口拼成中文提示，
 * 可能附带 HTTP 状态码或异常原文；本类不实现重试逻辑，也不会补发回调。
 */
public class ApiClient {

    /** 固定使用 application/json; charset=utf-8，服务端按 UTF-8 解析请求体。 */
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    /**
     * 进程内共享的 OkHttp 客户端：连接超时 4 秒，读、写超时各 6 秒。
     * 实例只创建一次、从不关闭；超时按单次请求计算，请求之间互不影响。
     */
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .build();

    /** 无额外配置的 Gson：按字段名直接映射 JSON，未知字段忽略，缺失字段保留 Java 默认值。 */
    private final Gson gson = new Gson();
    /** 提供 HTTP 基地址与登录令牌；本类只读取，不修改配置。 */
    private final ServerConfig config;

    /**
     * 单次异步请求的结果回调，onSuccess 与 onError 正常情况下互斥。
     * 两个方法都在 OkHttp 工作线程调用，不在主线程；实现方负责切换线程。
     * 只关心请求是否发出、不关心结果时，可以直接传 {@code null}。
     */
    public interface ApiCallback<T> {
        /** 请求成功且响应已解析；空响应体时 data 可能为 null。 */
        void onSuccess(T data);

        /** 网络失败、HTTP 非 2xx 或解析失败；message 可直接展示给用户。 */
        void onError(String message);
    }

    /**
     * 云存档传输对象，字段名与服务端 cloud_saves 记录一一对应。
     * 上传时服务端以 Bearer 令牌解析出的账号为准，不使用这里的 username 鉴权；
     * 各难度最高分与累计局数由服务端取新旧较大值合并，updatedAt 由服务端回填。
     */
    public static class CloudSaveDto {
        /** 账号名；上传时仅作展示，服务端会以令牌归属账号覆盖。 */
        public String username;
        /** EASY 难度历史最高分；负数按 0 处理。 */
        public int bestEasy;
        /** NORMAL 难度历史最高分；负数按 0 处理。 */
        public int bestNormal;
        /** HARD 难度历史最高分；负数按 0 处理。 */
        public int bestHard;
        /** 首选难度代码 EASY/NORMAL/HARD，默认 NORMAL；非法值在服务端按 NORMAL 存储。 */
        public String preferredDifficulty = "NORMAL";
        /** 背景音乐开关，默认开启。 */
        public boolean musicEnabled = true;
        /** 累计完成局数，服务端只增不减。 */
        public int totalGames;
        /** 服务端最后更新时间，格式 yyyy-MM-dd HH:mm:ss；客户端上传时通常留空。 */
        public String updatedAt;
    }

    /**
     * 注册与登录接口的响应体：成功时 HTTP 200，业务失败时 HTTP 400 或 401 且 ok=false，
     * 两种情况下 body 都是这个结构。
     */
    public static class AuthResponse {
        /** 服务端业务结果；false 表示用户名重复、密码错误、参数不合法等。 */
        public boolean ok;
        /** 可展示的中文结果说明，成功时也有内容，例如“注册成功”。 */
        public String message;
        /** 服务端规范化后的用户名（去首尾空白、换行与制表符替换为空格、最长 32 字符）。 */
        public String username;
        /** 本次登录生成的随机令牌，后续云存档请求放在 Authorization: Bearer 头里。 */
        public String token;
        /** 该账号当前的云存档快照，登录或注册成功后返回。 */
        public CloudSaveDto save;
    }

    /** 云端排行榜的单条记录；GET /api/ranks 返回的是该对象的 JSON 数组。 */
    public static class CloudRankItem {
        /** 服务端自增主键，用于稳定排序。 */
        public long id;
        /** 上传时填写的玩家名；服务端会去空白并截断到 32 字符。 */
        public String name;
        /** 得分；服务端按非负整数存储。 */
        public int score;
        /** 难度代码 EASY/NORMAL/HARD；非法值按 NORMAL 存储。 */
        public String difficulty;
        /** 存活时长（秒）；服务端按非负整数存储。 */
        public int survivalSeconds;
        /** 上榜时间，格式 yyyy-MM-dd HH:mm:ss，由服务端生成。 */
        public String recordTime;
    }

    /**
     * @param config 提供 HTTP 基地址与登录令牌的配置对象；构造时不读取网络状态，也不发请求
     */
    public ApiClient(ServerConfig config) {
        this.config = config;
    }

    /**
     * 注册新账号，服务端注册成功后直接返回登录令牌，客户端无需再调一次登录。
     *
     * <p>请求：POST {base}/api/auth/register，JSON 体 {"username","password"}，不带鉴权头。
     * 服务端要求用户名至少 2 位、密码至少 4 位。
     * <p>成功：HTTP 200，onSuccess 收到 ok=true 的 AuthResponse，其中 token 可用于云存档。
     * <p>失败：HTTP 400 时响应体仍是 AuthResponse（ok=false），其 message 会被提取为
     * onError 参数，而不是暴露原始 JSON；网络不可达或响应无法解析同样走 onError。
     * <p>密码以明文 JSON 走 HTTP 传输，仅适用于实验内网环境。
     */
    public void register(String username, String password, ApiCallback<AuthResponse> cb) {
        JsonObject body = new JsonObject();
        body.addProperty("username", username);
        body.addProperty("password", password);
        postJson("/api/auth/register", body.toString(), null, AuthResponse.class, cb);
    }

    /**
     * 登录已有账号，每次登录都会让服务端重新签发令牌，旧令牌随即失效。
     *
     * <p>请求：POST {base}/api/auth/login，JSON 体 {"username","password"}，不带鉴权头。
     * <p>成功：HTTP 200，onSuccess 收到 token 与 save（云存档快照），调用方应持久化两者。
     * <p>失败：HTTP 401，响应体的 AuthResponse.message（“账号不存在”“密码错误”等）作为
     * onError 参数；网络与解析异常的处理同 {@link #register}。
     */
    public void login(String username, String password, ApiCallback<AuthResponse> cb) {
        JsonObject body = new JsonObject();
        body.addProperty("username", username);
        body.addProperty("password", password);
        postJson("/api/auth/login", body.toString(), null, AuthResponse.class, cb);
    }

    /**
     * 拉取当前令牌对应账号的云存档。
     *
     * <p>请求：GET {base}/api/cloud/save，带 Authorization: Bearer &lt;token&gt;。
     * 未登录时令牌为空串，本方法不会添加鉴权头，服务端会返回 401。
     * <p>成功：onSuccess 收到 CloudSaveDto。
     * <p>失败：401 或其他非 2xx 走 onError，文本形如 "请求失败 (401): {...}"，
     * 不会像登录接口那样单独提取 message。
     */
    public void fetchCloudSave(ApiCallback<CloudSaveDto> cb) {
        getJson("/api/cloud/save", config.getToken(), CloudSaveDto.class, cb);
    }

    /**
     * 上传本地云存档，服务端按字段合并后返回最新快照。
     *
     * <p>请求：POST {base}/api/cloud/save，带 Bearer 鉴权，请求体是 CloudSaveDto 的 JSON。
     * 最高分与累计局数由服务端取新旧较大值，音乐开关与首选难度以本次上传为准。
     * <p>成功：onSuccess 收到服务端合并后的完整存档，可直接用它刷新界面。
     * <p>失败：401（未登录/令牌失效）与其他非 2xx 均走 onError。
     */
    public void uploadCloudSave(CloudSaveDto save, ApiCallback<CloudSaveDto> cb) {
        postJson("/api/cloud/save", gson.toJson(save), config.getToken(), CloudSaveDto.class, cb);
    }

    /**
     * 上传一条云端排行榜记录，接口匿名开放。
     *
     * <p>请求：POST {base}/api/ranks，JSON 体
     * {"name","score","difficulty","survivalSeconds"}，不附加 Authorization 头。
     * 服务端会把空名字改成 Player、负数改 0、非法难度改成 NORMAL。
     * <p>成功：onSuccess 收到服务端原始响应字符串，形如 {"code":200,"entry":{...}}，
     * 本方法不解析它。
     * <p>失败：非 2xx 时 onError 为 "HTTP 状态码: 响应体"；网络异常时 onError 只包含
     * 异常原文，没有中文前缀。cb 可以为 null。
     */
    public void uploadRank(String name, int score, String difficulty, int survivalSeconds, ApiCallback<String> cb) {
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        body.addProperty("score", score);
        body.addProperty("difficulty", difficulty);
        body.addProperty("survivalSeconds", survivalSeconds);
        // 排行榜写入是匿名接口，这里刻意不添加 Authorization 头。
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

    /**
     * 按难度拉取云端排行榜前 30 名。
     *
     * <p>请求：GET {base}/api/ranks?difficulty=&lt;code&gt;&amp;limit=30，无鉴权。
     * 难度代码原样拼入 URL，不做 URL 编码；服务端按分数降序、同分按 id 升序返回数组。
     * <p>成功：响应体解析成 List&lt;CloudRankItem&gt;；响应体缺失时按 "[]" 处理，但空字符串
     * 经 Gson 解析会得到 null，因此 onSuccess 的列表可能为 null 或空列表。
     * <p>失败：非 2xx 时 onError 只有 "HTTP 状态码"（不含响应体）；JSON 解析失败时
     * onError 为 "解析排行榜失败: ..."；网络异常为 "连接服务端失败: ..."。
     */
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

    /**
     * 拉取当日的挑战参数与公告。
     *
     * <p>请求：GET {base}/api/daily，无鉴权；服务端按当天日期生成固定的一组参数。
     * <p>成功：onSuccess 收到 DailyChallengeConfig；HTTP 错误或解析失败走 onError，
     * 调用方需要自备离线配置，不能假定一定拿到有效对象。
     */
    public void fetchDailyChallenge(ApiCallback<DailyChallengeConfig> cb) {
        getJson("/api/daily", null, DailyChallengeConfig.class, cb);
    }

    /**
     * 云存档与每日挑战两个 GET 接口的公共实现；排行榜 GET 有自己的解析逻辑，不走这里。
     *
     * <p>URL 由 {@link ServerConfig#getHttpBaseUrl()} 与 path 拼接；bearerToken 非 null 且
     * 非空时添加 "Authorization: Bearer &lt;token&gt;" 头，否则不带鉴权头。
     * 响应体整体读成字符串，2xx 时用 Gson 反序列化为 clazz；2xx 且 body 为空时 parsed
     * 为 null，仍会回调 onSuccess，由调用方决定是否接受。
     * <p>非 2xx 映射为 "请求失败 (状态码): 响应体"；读取响应体或解析 JSON 抛出的异常
     * 统一映射为 "数据解析失败: ..."。只要 HTTP 2xx 就视为成功，本方法不检查业务字段
     * （例如 ok=false）。
     */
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

    /**
     * 注册、登录与云存档三个 JSON POST 接口的公共实现；排行榜上传不走这里。
     *
     * <p>请求使用 application/json 请求体；bearerToken 非 null 且非空时添加 Bearer 鉴权头。
     * 响应体先尝试解析成 clazz（解析异常被静默忽略，parsed 可能为 null），再按以下顺序判定：
     * 1) HTTP 2xx 且 parsed 非 null → onSuccess(parsed)；
     * 2) 解析结果是 AuthResponse 且 message 非空 → onError(message)，用于展示注册/登录的
     *    业务错误；
     * 3) 其余情况 → onError("HTTP 状态码: 原始响应体")。
     * 网络异常单独回调 "连接服务器失败: ..."。只有 HTTP 2xx 与解析成功同时成立才算成功。
     * 若 onResponse 里读取响应体本身抛出 IOException，该异常会交给 OkHttp 处理，
     * 本次请求不会再触发任何回调。
     */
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
