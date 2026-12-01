# AircraftWar2026（COMP3060 软件构造实践 · 中期版本）

小组成员：孙昊（24101119，2024311009）、林荣达（24101119，2024311536）

## 当前阶段（实验二 ～ 实验四）

- **实验二（代码迁移）**：完整复用上学期 `AircraftWar-base1.0`（Lab 6）领域模型（5 类敌机含 Boss、5 类道具、3 档难度、8 种射击策略、工厂/策略/观察者/模板方法模式），替换为 `SurfaceView + Canvas` 双缓冲子线程渲染、`BitmapFactory` 缓存、`MotionEvent` 虚拟坐标触控。
- **实验三（界面与音效）**：难度选择主界面、音乐开关、`MyMediaPlayer`（普通 BGM 与 Boss BGM 自动切换）、`MySoundPool`（击中/炸弹/补给/结束音效）、主线程 `Handler` 处理游戏结束与页面跳转。
- **实验四（排行榜与 SQLite）**：复用 `ScoreDao` 接口新增 `SqliteScoreDao` + `RankDbHelper`（`rank.db`），`RankActivity` 使用 `ListView + BaseAdapter(ViewHolder)` 展示分难度榜单，支持第一名高亮、删除、新增及游戏结束后自动保存并跳转排行榜。

## 构建与运行

```bash
./gradlew testDebugUnitTest assembleDebug
```

- Android 工程语言：Java 11，`minSdk = 30`，`compileSdk = 36`
- 调试 APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`
