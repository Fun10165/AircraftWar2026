# AircraftWar2026（COMP3060 软件构造实践）

小组成员：孙昊（24101119，2024311009）、林荣达（24101119，2024311536）

## 工程清单

1. **Android 客户端**：`~/AndroidStudioProjects/AircraftWar2026`（Java，minSdk 30，targetSdk 36）
2. **独立 Java 服务端**：`~/AndroidStudioProjects/AircraftWar2026Server`（JDK 17+，内置 `HttpServer :8080` + `ServerSocket :8888` + SQLite）

## 功能覆盖（实验二 ～ 实验五 + 开题任务书）

- **实验二（代码迁移）**：完整复用上学期 `AircraftWar-base1.0`（Lab 6）领域模型（5 类敌机含 Boss、5 类道具、3 档难度、8 种射击策略、工厂/策略/观察者/模板方法模式），替换为 `SurfaceView + Canvas` 双缓冲子线程渲染、`BitmapFactory` 缓存、`MotionEvent` 虚拟坐标触控。
- **实验三（界面与音效）**：难度选择主界面、音乐开关、`MyMediaPlayer`（普通 BGM 与 Boss BGM 自动切换）、`MySoundPool`（击中/炸弹/补给/结束音效）、主线程 `Handler` 处理游戏结束与页面跳转。
- **实验四（排行榜与 SQLite）**：复用 `ScoreDao` 接口新增 `SqliteScoreDao` + `RankDbHelper`（`rank.db`），`RankActivity` 使用 `ListView + BaseAdapter(ViewHolder)` 展示分难度榜单，支持第一名高亮、删除与新增。
- **实验五（网络功能全四项）**：
  1. **实时双人联机对战（TCP Socket :8888）**：支持快速匹配与房间号组队，行分帧 JSON 实时同步双方得分/血量/坐标（含对手虚影与 HUD），双方阵亡后由服务端权威裁决胜负。
  2. **云端排行榜（HTTP :8080 `/api/ranks`）**：OkHttp 异步上传与拉取全服分难度榜单，与本地 SQLite 榜一键切换。
  3. **账号登录与云存档（HTTP :8080 `/api/auth/*`, `/api/cloud/save`）**：加盐 SHA-256 密码存储、Bearer Token 鉴权、跨设备同步三档最高分与偏好设置。
  4. **每日挑战与公告（HTTP :8080 `/api/daily`）**：按日期动态下发公告与挑战参数（刷怪速率、血量倍率、Boss 阈值、补给加成），客户端实时生效。

## 快速运行

### 1. 启动独立服务端
```bash
cd ~/AndroidStudioProjects/AircraftWar2026Server
./gradlew run
```
默认监听：HTTP `8080`、TCP Socket `8888`（模拟器内访问宿主机默认已填 `10.0.2.2`；真机联调在「账号与云存档」或「联机对战」页填入 PC 局域网 IP 即可）。

### 2. 编译与安装 Android 客户端
```bash
cd ~/AndroidStudioProjects/AircraftWar2026
./gradlew testDebugUnitTest assembleDebug
```
APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

### 3. 推送到 GitHub
```bash
cd ~/AndroidStudioProjects/AircraftWar2026
git remote add origin https://github.com/Fun10165/AircraftWar2026.git
git push -u origin main
```

### 4. 期末检查演示（本机双模拟器）

1. 启动服务端：`cd ~/AndroidStudioProjects/AircraftWar2026Server && ./gradlew run`（保持终端运行）。
2. 启动两个模拟器，各安装 `app-debug.apk`（或直接 `./gradlew installDebug`）。
3. 两端进入「双人实时联机对战」：房间号留空即快速匹配；匹配成功后实时看到对方得分、血量与虚影位置，双方阵亡后服务端裁决胜负。
4. 云端排行榜：主界面「本地 / 云端排行榜」切换到云端；账号页注册或登录后可验证云存档同步。
5. 每日挑战：主界面点「刷新公告」拉取服务端下发的当日挑战参数。
