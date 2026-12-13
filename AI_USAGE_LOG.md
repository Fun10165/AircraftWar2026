# AI 使用日志（COMP3060 软件构造实践）

记录从桌面版 `AircraftWar-base1.0`（Lab 6 定稿）迁移至 Android 端 `AircraftWar2026` 及独立服务端 `AircraftWar2026Server` 过程中借助 AI 辅助的设计、改造与验证记录。

| 阶段 | 原本想怎么做 | 采纳了什么 | 我改了什么 / 验证方式 |
|---|---|---|---|
| 实验二 Step 1：工程搭建 | 手动新建 Android Studio Empty Views Activity（Java，minSdk 30） | 参考课程 `SurfaceViewDemo` 的 Gradle 9 + AGP 9.1.0 + compileSdk 36 配置搭建最小工程 | 配置 `namespace = "edu.hitsz.aircraftwar2026"`，本地 `./gradlew assembleDebug` 编译通过 |
| 实验二 Step 2：资源与图片 | 直接复制 `src/images/` 到 `res/drawable/` | 发现 `elitePlus.png`、`elitePro.png`、`prop_bulletPlus.png` 含大写字母会导致 R 生成失败；且按屏幕密度自动缩放会破坏 `512x768` 碰撞盒 | 重命名为全小写 `elite_plus.png`、`elite_pro.png`、`prop_bullet_plus.png`；`ImageManager` 改用 `ApplicationContext` + `BitmapFactory.Options.inScaled = false` 一次性解码缓存 |
| 实验二 Step 3-4：游戏循环与触控 | 将 Swing `JPanel + Timer` 改为 `SurfaceView + Runnable` | 采用虚拟坐标系（512×768）+ `Canvas.scale(scaleX, scaleY)` 适配任意分辨率；触控事件在 UI 线程写入 `volatile` 目标坐标，游戏线程消费 | 保留原有 5 类敌机、5 类道具、8 个射击策略、工厂/策略/观察者/模板方法模式；在 `surfaceDestroyed` 中停止线程并 `join(500)` 防止泄漏 |
| 实验三：界面、音频与 Handler | 添加难度选择页、音乐开关、BGM/音效、结束跳转 | 拆分 `MyMediaPlayer`（普通 BGM 与 Boss BGM 自动暂停/恢复切换）与 `MySoundPool`（子弹/炸弹/道具/结束短音效），由 `AudioController` 桥接 `BaseGame` | `GameActivity` 在主线程创建 `Handler(Looper.getMainLooper())` 接收 `MSG_GAME_OVER`，确保 UI 弹窗与跳转均在主线程执行 |
| 实验四：排行榜与 SQLite | 复用桌面版 `ScoreDao` 接口与 `ScoreRecord`，替换文件存储为 SQLite | 新增 `RankDbHelper`（`rank.db`）和 `SqliteScoreDao`，保留 `ScoreDao` 三方法签名不变；列表用 `ListView + BaseAdapter(ViewHolder)` | 支持按三档难度分榜查询（`ORDER BY score DESC`）、第一名高亮、单行删除与手动添加记录，并补充 Android 15/16 edge-to-edge 系统栏适配 |
| 数值平衡调优（AI 自动化压测） | 直接沿用桌面版 `GameConfig` 参数 | 编写三档水平自动游玩 AI 压测三难度，发现原版撞机秒杀 + 英雄射速/弹速过慢导致普通/困难熟手存活不足 22 秒 | 拆分英雄与敌机射击周期（`HERO_SHOOT_CYCLE=8`）、提升英雄弹速（5→14）、降低王牌下冲速度（15→8）、缩小飞机判定盒至 0.72、撞机改为扣血 + 1 秒无敌闪烁帧；复测三难度呈平滑梯度（简单 180s / 普通 111s / 困难 56s） |
| 暂停与击落统计（中期后增强） | 无 | 右上角暂停键 + 暂停面板实时显示五类敌机击落数；HUD 常驻击落统计 | `BaseGame` 统计五类击杀数并随 `MSG_GAME_OVER` 传回主线程；`activity_game.xml` 新增暂停按钮与暂停面板 |
| 音频电平修复 | 直接使用原始 WAV | 发现部分音效振幅过低（-15~-21 dB），8-bit 炸弹音在 SoundPool 中失真 | 归一化低振幅 WAV、把 8-bit 转 16-bit PCM，并调整播放音量 |
| 实验五：网络对战与扩展功能 | 实现双人联机对战（TCP Socket）+ 账号登录云存档 + 云端排行榜 + 每日挑战公告 | 独立 `AircraftWar2026Server` 同时启动 `HttpServer:8080` 与 `ServerSocket:8888`（换行分帧 JSON），Android 端用 OkHttp 异步回调 + 独立 Socket 读线程 + `runOnUiThread` | 编写 `ServerIntegrationTest` 实测注册登录、云存档读写、云榜排序、每日挑战以及双客户端 Socket 匹配/实时同步/双方阵亡胜负裁决；并在本机模拟器安装 APK 冒烟验证 |
