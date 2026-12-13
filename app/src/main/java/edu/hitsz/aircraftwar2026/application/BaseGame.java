package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.AceEnemy;
import edu.hitsz.aircraftwar2026.aircraft.BossEnemy;
import edu.hitsz.aircraftwar2026.aircraft.EliteEnemy;
import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.aircraft.MobEnemy;
import edu.hitsz.aircraftwar2026.aircraft.SharpEnemy;
import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.factory.AceEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.BossEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.EliteEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.EnemyFactory;
import edu.hitsz.aircraftwar2026.factory.MobEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.SharpEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.SupplyFactory;
import edu.hitsz.aircraftwar2026.factory.SupplyFactory.SupplyType;
import edu.hitsz.aircraftwar2026.supply.AbstractSupply;
import edu.hitsz.aircraftwar2026.supply.BombSupply;
import edu.hitsz.aircraftwar2026.supply.EffectSupplySubject;
import edu.hitsz.aircraftwar2026.supply.FreezeSupply;

import java.util.LinkedList;
import java.util.List;

/**
 * Android SurfaceView game engine migrated from Swing Game.java.
 * Preserves the Template Method pattern for Easy/Normal/Hard difficulties,
 * uses a virtual 512x768 coordinate system scaled to screen dimensions,
 * and supports audio callbacks, Handler game-over messages, Daily Challenge modifiers, and Online PvP overlay.
 */
public abstract class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "BaseGame";
    public static final int MSG_GAME_OVER = 1001;
    public static final String KEY_SCORE = "score";
    public static final String KEY_SURVIVAL_SECONDS = "survivalSeconds";
    public static final String KEY_MOB_KILLED = "mobKilled";
    public static final String KEY_ELITE_KILLED = "eliteKilled";
    public static final String KEY_SHARP_KILLED = "sharpKilled";
    public static final String KEY_ACE_KILLED = "aceKilled";
    public static final String KEY_BOSS_KILLED = "bossKilled";

    public interface OnlineStateListener {
        void onLocalStateChanged(int score, int hp, int x, int y, boolean alive);
        void onLocalPlayerDead(int finalScore);
    }

    private final Difficulty difficulty;
    private final Handler mainHandler;
    private final SurfaceHolder surfaceHolder;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hudTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hudBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rivalGhostPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect bgSrcRect = new Rect();
    private final RectF bgDstTop = new RectF();
    private final RectF bgDstBottom = new RectF();

    private volatile boolean mbLoop = false;
    private volatile boolean paused = false;
    private Thread renderThread;

    private int surfaceWidth = GameConfig.WINDOW_WIDTH;
    private int surfaceHeight = GameConfig.WINDOW_HEIGHT;
    private float scaleX = 1.0f;
    private float scaleY = 1.0f;

    private int backGroundTop = 0;
    private final int timeInterval = GameConfig.TIME_INTERVAL;

    private final HeroAircraft heroAircraft;
    private final List<AbstractAircraft> enemyAircrafts = new LinkedList<>();
    private final List<BaseBullet> heroBullets = new LinkedList<>();
    private final List<BaseBullet> enemyBullets = new LinkedList<>();
    private final List<AbstractSupply> supplies = new LinkedList<>();

    protected double enemySpawnCycle = GameConfig.ENEMY_SPAWN_CYCLE;
    private int enemySpawnCounter = 0;
    protected double shootCycle = GameConfig.SHOOT_CYCLE;
    private int heroShootCounter = 0;
    private int enemyShootCounter = 0;
    private int heroInvincibleUntilTick = 0;

    private int score = 0;
    private long startTimeMs = 0L;
    private long pauseStartMs = 0L;
    private long pausedAccumulatedMs = 0L;
    private volatile int mobKilled = 0;
    private volatile int eliteKilled = 0;
    private volatile int sharpKilled = 0;
    private volatile int aceKilled = 0;
    private volatile int bossKilled = 0;
    private boolean gameOverFlag = false;
    private boolean gameOverHandled = false;

    private final EnemyFactory mobEnemyFactory = new MobEnemyFactory();
    private final EnemyFactory eliteEnemyFactory = new EliteEnemyFactory();
    private final EnemyFactory sharpEnemyFactory = new SharpEnemyFactory();
    private final EnemyFactory aceEnemyFactory = new AceEnemyFactory();
    private final EnemyFactory bossEnemyFactory = new BossEnemyFactory();

    private int nextBossSpawnScore = GameConfig.BOSS_SPAWN_SCORE_THRESHOLD;
    protected int tickCount = 0;
    protected int difficultyLevel = 0;
    protected int bossSpawnCount = 0;

    // Thread-safe touch target updated from UI thread, consumed on game loop thread
    private volatile boolean hasTouchTarget = false;
    private volatile int touchTargetX = GameConfig.WINDOW_WIDTH / 2;
    private volatile int touchTargetY = GameConfig.WINDOW_HEIGHT - 100;

    // Optional Lab 3 Audio callback
    private GameAudioCallback audioCallback;

    // Optional Lab 5 Daily Challenge modifier
    private DailyChallengeConfig dailyChallenge;

    // Optional Lab 5 Online PvP state
    private boolean onlineMode = false;
    private OnlineStateListener onlineStateListener;
    private volatile String rivalName = "对手";
    private volatile int rivalScore = 0;
    private volatile int rivalHp = GameConfig.HERO_HP;
    private volatile int rivalX = GameConfig.WINDOW_WIDTH / 2;
    private volatile int rivalY = GameConfig.WINDOW_HEIGHT - 120;
    private volatile boolean rivalAlive = true;
    private int lastReportedScore = -1;
    private int stateSyncCounter = 0;

    public BaseGame(Context context, Difficulty difficulty, Handler mainHandler) {
        super(context);
        this.difficulty = difficulty != null ? difficulty : Difficulty.EASY;
        this.mainHandler = mainHandler;

        ImageManager.init(context.getApplicationContext());
        ImageManager.setBackground(this.difficulty);

        this.heroAircraft = HeroAircraft.getInstance();
        this.heroAircraft.reset();
        this.touchTargetX = heroAircraft.getLocationX();
        this.touchTargetY = heroAircraft.getLocationY();

        this.surfaceHolder = getHolder();
        this.surfaceHolder.addCallback(this);
        setFocusable(true);

        hudTextPaint.setColor(Color.WHITE);
        hudTextPaint.setTextSize(22f);
        hudTextPaint.setFakeBoldText(true);

        hudBgPaint.setColor(Color.argb(140, 11, 19, 43));

        rivalGhostPaint.setAlpha(115);

        setOnTouchListener((v, event) -> handleTouchEvent(event));
    }

    public void setAudioCallback(GameAudioCallback callback) {
        this.audioCallback = callback;
    }

    public void setDailyChallenge(DailyChallengeConfig config) {
        this.dailyChallenge = config;
        if (config != null && config.bossScoreThreshold > 0) {
            this.nextBossSpawnScore = config.bossScoreThreshold;
        }
    }

    public void enableOnlineMode(String rivalName, OnlineStateListener listener) {
        this.onlineMode = true;
        this.rivalName = (rivalName != null && !rivalName.isEmpty()) ? rivalName : "对手";
        this.onlineStateListener = listener;
    }

    public void updateRivalState(String name, int score, int hp, int x, int y, boolean alive) {
        if (name != null && !name.isEmpty()) {
            this.rivalName = name;
        }
        this.rivalScore = score;
        this.rivalHp = hp;
        this.rivalX = x;
        this.rivalY = y;
        this.rivalAlive = alive;
    }

    public void markRivalDead(int finalRivalScore) {
        this.rivalScore = finalRivalScore;
        this.rivalHp = 0;
        this.rivalAlive = false;
    }

    public void pauseGame() {
        if (!paused) {
            paused = true;
            pauseStartMs = System.currentTimeMillis();
        }
    }

    public void resumeGame() {
        if (paused) {
            if (pauseStartMs > 0L) {
                pausedAccumulatedMs += Math.max(0L, System.currentTimeMillis() - pauseStartMs);
                pauseStartMs = 0L;
            }
            paused = false;
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public int getHeroHp() {
        return Math.max(0, heroAircraft.getHp());
    }

    public int getMobKilled() { return mobKilled; }
    public int getEliteKilled() { return eliteKilled; }
    public int getSharpKilled() { return sharpKilled; }
    public int getAceKilled() { return aceKilled; }
    public int getBossKilled() { return bossKilled; }
    public int getTotalKilled() { return mobKilled + eliteKilled + sharpKilled + aceKilled + bossKilled; }

    public String getKillSummaryText() {
        return "普通敌机：" + mobKilled + " 架\n"
                + "精英敌机：" + eliteKilled + " 架\n"
                + "尖兵敌机：" + sharpKilled + " 架\n"
                + "王牌敌机：" + aceKilled + " 架\n"
                + "Boss 敌机：" + bossKilled + " 架\n"
                + "累计击落：" + getTotalKilled() + " 架";
    }

    public void stopGame() {
        mbLoop = false;
        if (audioCallback != null) {
            audioCallback.onStopAllLoopMusic();
        }
        Thread t = renderThread;
        if (t != null && t != Thread.currentThread()) {
            t.interrupt();
            try {
                t.join(500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        renderThread = null;
    }

    private boolean handleTouchEvent(MotionEvent event) {
        if (gameOverFlag || paused) {
            return true;
        }
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            float vx = event.getX() / Math.max(scaleX, 0.001f);
            float vy = event.getY() / Math.max(scaleY, 0.001f);
            int clampedX = Math.max(20, Math.min(GameConfig.WINDOW_WIDTH - 20, Math.round(vx)));
            int clampedY = Math.max(20, Math.min(GameConfig.WINDOW_HEIGHT - 20, Math.round(vy)));
            touchTargetX = clampedX;
            touchTargetY = clampedY;
            hasTouchTarget = true;
        }
        return true;
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        ImageManager.init(getContext().getApplicationContext());
        ImageManager.setBackground(difficulty);
        startTimeMs = System.currentTimeMillis();
        if (audioCallback != null) {
            audioCallback.onStartBgm();
        }
        mbLoop = true;
        renderThread = new Thread(this, "AircraftWar-GameLoop");
        renderThread.start();
        Log.d(TAG, "surfaceCreated: started game loop for " + difficulty.getCode());
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        if (width > 0 && height > 0) {
            surfaceWidth = width;
            surfaceHeight = height;
            scaleX = (float) width / (float) GameConfig.WINDOW_WIDTH;
            scaleY = (float) height / (float) GameConfig.WINDOW_HEIGHT;
            Log.d(TAG, "surfaceChanged: " + width + "x" + height + " scale=(" + scaleX + "," + scaleY + ")");
        }
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        Log.d(TAG, "surfaceDestroyed: stopping game loop");
        stopGame();
    }

    @Override
    public void run() {
        while (mbLoop) {
            long frameStart = System.currentTimeMillis();
            if (!paused && !gameOverFlag) {
                runGameTick();
            }
            drawFrame();
            long elapsed = System.currentTimeMillis() - frameStart;
            long sleepMs = timeInterval - elapsed;
            if (sleepMs > 0) {
                try {
                    Thread.sleep(sleepMs);
                } catch (InterruptedException e) {
                    if (!mbLoop) {
                        break;
                    }
                }
            }
        }
    }

    private void runGameTick() {
        if (hasTouchTarget) {
            heroAircraft.setLocation(touchTargetX, touchTargetY);
        }

        tickCount++;
        applyTimeProgression();

        enemySpawnCounter++;
        spawnBossIfNeeded();
        double effectiveSpawnCycle = getEnemySpawnCycle();
        if (dailyChallenge != null && dailyChallenge.enemySpawnScale > 0.2) {
            effectiveSpawnCycle = Math.max(GameConfig.MIN_ENEMY_SPAWN_CYCLE,
                    effectiveSpawnCycle * dailyChallenge.enemySpawnScale);
        }
        if (enemySpawnCounter >= effectiveSpawnCycle) {
            enemySpawnCounter = 0;
            if (enemyAircrafts.size() < getEnemyMaxNumber()) {
                enemyAircrafts.add(createEnemyAircraft());
            }
        }

        shootAction();
        bulletsMoveAction();
        aircraftsMoveAction();
        suppliesMoveAction();
        boundCheckAction();
        crashCheckAction();
        vanishDeadAction();
        postProcessAction();

        if (onlineMode && onlineStateListener != null) {
            stateSyncCounter++;
            if (score != lastReportedScore || stateSyncCounter >= 5) {
                lastReportedScore = score;
                stateSyncCounter = 0;
                onlineStateListener.onLocalStateChanged(
                        score, heroAircraft.getHp(),
                        heroAircraft.getLocationX(), heroAircraft.getLocationY(),
                        heroAircraft.getHp() > 0);
            }
        }

        checkResultAction();
    }

    private void shootAction() {
        heroShootCounter++;
        if (heroShootCounter >= GameConfig.HERO_SHOOT_CYCLE) {
            heroShootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());
        }
        enemyShootCounter++;
        if (enemyShootCounter >= getShootCycle()) {
            enemyShootCounter = 0;
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (!enemyAircraft.notValid()) {
                    enemyBullets.addAll(enemyAircraft.shoot());
                }
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void aircraftsMoveAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }

    private void suppliesMoveAction() {
        for (AbstractSupply supply : supplies) {
            supply.forward();
        }
    }

    private void crashCheckAction() {
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid() || heroAircraft.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet) || bullet.crash(heroAircraft)) {
                if (tickCount >= heroInvincibleUntilTick) {
                    heroAircraft.decreaseHp(bullet.getDamage());
                }
                if (audioCallback != null) {
                    audioCallback.onBulletHit();
                }
                bullet.vanish();
            }
        }

        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (bullet.notValid()) {
                    break;
                }
                if (enemyAircraft.notValid()) {
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    enemyAircraft.decreaseHp(bullet.getDamage());
                    if (audioCallback != null) {
                        audioCallback.onBulletHit();
                    }
                    bullet.vanish();
                    if (enemyAircraft.getHp() <= 0) {
                        enemyAircraft.vanish();
                        handleEnemyDestroyed(enemyAircraft);
                    }
                    break;
                }
            }
        }

        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft.notValid() || heroAircraft.notValid()) {
                continue;
            }
            if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                boolean isBoss = enemyAircraft instanceof BossEnemy;
                if (!isBoss) {
                    enemyAircraft.vanish();
                    handleEnemyDestroyed(enemyAircraft);
                }
                if (tickCount >= heroInvincibleUntilTick) {
                    heroAircraft.decreaseHp(isBoss ? GameConfig.BOSS_CRASH_DAMAGE : GameConfig.HERO_CRASH_DAMAGE);
                    heroInvincibleUntilTick = tickCount + GameConfig.HERO_INVINCIBLE_TICKS;
                    if (audioCallback != null) {
                        audioCallback.onBulletHit();
                    }
                }
            }
        }

        for (AbstractSupply supply : supplies) {
            if (supply.notValid() || heroAircraft.notValid()) {
                continue;
            }
            if (heroAircraft.crash(supply) || supply.crash(heroAircraft)) {
                if (audioCallback != null) {
                    if (supply instanceof BombSupply) {
                        audioCallback.onBombExplosion();
                    } else {
                        audioCallback.onGetSupply();
                    }
                }
                registerSupplyEffectObservers(supply);
                List<AbstractAircraft> aliveBeforeBomb = null;
                if (supply instanceof BombSupply) {
                    aliveBeforeBomb = new LinkedList<>();
                    for (AbstractAircraft e : enemyAircrafts) {
                        if (!e.notValid()) {
                            aliveBeforeBomb.add(e);
                        }
                    }
                }
                supply.activate();
                if (supply instanceof BombSupply) {
                    addBombScore((BombSupply) supply);
                    if (aliveBeforeBomb != null) {
                        for (AbstractAircraft e : aliveBeforeBomb) {
                            if (e.notValid() || e.getHp() <= 0) {
                                recordEnemyKill(e);
                            }
                        }
                    }
                }
                supply.vanish();
            }
        }
    }

    private void boundCheckAction() {
        checkBoundsAndVanish(heroBullets);
        checkBoundsAndVanish(enemyBullets);
        checkBoundsAndVanish(enemyAircrafts);
        checkBoundsAndVanish(supplies);
    }

    private void checkBoundsAndVanish(List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject obj : objects) {
            if (obj.notValid()) {
                continue;
            }
            switch (obj.getBoundMode()) {
                case ALL:
                    obj.vanishIfOutOfBounds();
                    break;
                case BOTTOM_ONLY:
                    obj.vanishIfBottomExceed();
                    break;
                case NONE:
                default:
                    break;
            }
        }
    }

    private void vanishDeadAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid() && enemyAircraft.getHp() <= 0) {
                enemyAircraft.vanish();
            }
        }
        if (!heroAircraft.notValid() && heroAircraft.getHp() <= 0) {
            heroAircraft.vanish();
        }
    }

    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        supplies.removeIf(AbstractFlyingObject::notValid);
    }

    private void checkResultAction() {
        if (heroAircraft.getHp() <= 0) {
            gameOverFlag = true;
            if (!gameOverHandled) {
                gameOverHandled = true;
                mbLoop = false;
                if (audioCallback != null) {
                    audioCallback.onStopAllLoopMusic();
                    audioCallback.onGameOver();
                }
                if (onlineMode && onlineStateListener != null) {
                    onlineStateListener.onLocalPlayerDead(score);
                }
                long activeMs = Math.max(0L, System.currentTimeMillis() - startTimeMs - pausedAccumulatedMs);
                int survivalSeconds = (int) (activeMs / 1000L);
                if (mainHandler != null) {
                    Message msg = Message.obtain(mainHandler, MSG_GAME_OVER);
                    Bundle data = new Bundle();
                    data.putInt(KEY_SCORE, score);
                    data.putInt(KEY_SURVIVAL_SECONDS, survivalSeconds);
                    data.putInt(KEY_MOB_KILLED, mobKilled);
                    data.putInt(KEY_ELITE_KILLED, eliteKilled);
                    data.putInt(KEY_SHARP_KILLED, sharpKilled);
                    data.putInt(KEY_ACE_KILLED, aceKilled);
                    data.putInt(KEY_BOSS_KILLED, bossKilled);
                    msg.setData(data);
                    mainHandler.sendMessage(msg);
                }
            }
        }
    }

    private void drawFrame() {
        Canvas canvas = null;
        try {
            canvas = surfaceHolder.lockCanvas();
            if (canvas == null) {
                return;
            }
            canvas.save();
            canvas.scale(scaleX, scaleY);

            drawScrollingBackground(canvas);
            drawObjects(canvas, enemyBullets);
            drawObjects(canvas, heroBullets);
            drawObjects(canvas, enemyAircrafts);
            drawObjects(canvas, supplies);

            // In Online PvP mode, render a translucent rival ghost fighter
            if (onlineMode && rivalAlive && ImageManager.HERO_IMAGE != null) {
                canvas.drawBitmap(
                        ImageManager.HERO_IMAGE,
                        rivalX - ImageManager.HERO_IMAGE.getWidth() / 2f,
                        rivalY - ImageManager.HERO_IMAGE.getHeight() / 2f,
                        rivalGhostPaint);
            }

            if (ImageManager.HERO_IMAGE != null) {
                boolean blinking = tickCount < heroInvincibleUntilTick && (tickCount / 2) % 2 == 0;
                if (!blinking) {
                    canvas.drawBitmap(
                            ImageManager.HERO_IMAGE,
                            heroAircraft.getLocationX() - ImageManager.HERO_IMAGE.getWidth() / 2f,
                            heroAircraft.getLocationY() - ImageManager.HERO_IMAGE.getHeight() / 2f,
                            paint);
                }
            }

            drawHud(canvas);
            canvas.restore();
        } catch (Exception e) {
            Log.e(TAG, "drawFrame error", e);
        } finally {
            if (canvas != null) {
                try {
                    surfaceHolder.unlockCanvasAndPost(canvas);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void drawScrollingBackground(Canvas canvas) {
        Bitmap bg = ImageManager.BACKGROUND_IMAGE;
        if (bg == null) {
            canvas.drawColor(Color.rgb(11, 19, 43));
            return;
        }
        bgSrcRect.set(0, 0, bg.getWidth(), bg.getHeight());
        bgDstTop.set(0, backGroundTop - GameConfig.WINDOW_HEIGHT, GameConfig.WINDOW_WIDTH, backGroundTop);
        bgDstBottom.set(0, backGroundTop, GameConfig.WINDOW_WIDTH, backGroundTop + GameConfig.WINDOW_HEIGHT);
        canvas.drawBitmap(bg, bgSrcRect, bgDstTop, paint);
        canvas.drawBitmap(bg, bgSrcRect, bgDstBottom, paint);

        if (!paused && !gameOverFlag) {
            backGroundTop += 2;
            if (backGroundTop >= GameConfig.WINDOW_HEIGHT) {
                backGroundTop = 0;
            }
        }
    }

    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject obj : objects) {
            Bitmap bmp = obj.getImage();
            if (bmp != null) {
                canvas.drawBitmap(
                        bmp,
                        obj.getLocationX() - bmp.getWidth() / 2f,
                        obj.getLocationY() - bmp.getHeight() / 2f,
                        paint);
            }
        }
    }

    private void drawHud(Canvas canvas) {
        // Left HUD card: Score + Life + 5-type enemy kill stats (offset below Android 15/16 status bar)
        canvas.drawRoundRect(new RectF(10, 44, 290, 168), 12, 12, hudBgPaint);
        hudTextPaint.setColor(Color.rgb(255, 209, 102));
        hudTextPaint.setTextSize(21f);
        canvas.drawText("SCORE: " + score, 22, 72, hudTextPaint);
        hudTextPaint.setColor(Color.rgb(91, 224, 190));
        canvas.drawText("LIFE: " + Math.max(0, heroAircraft.getHp()), 22, 100, hudTextPaint);

        hudTextPaint.setTextSize(14f);
        hudTextPaint.setColor(Color.rgb(225, 232, 240));
        canvas.drawText("普通:" + mobKilled + "  精英:" + eliteKilled + "  尖兵:" + sharpKilled, 22, 128, hudTextPaint);
        hudTextPaint.setColor(Color.rgb(255, 196, 107));
        canvas.drawText("王牌:" + aceKilled + "  Boss:" + bossKilled + "  共:" + getTotalKilled(), 22, 152, hudTextPaint);

        // Right HUD card: Rival info in online mode OR daily challenge badge in single player
        if (onlineMode) {
            canvas.drawRoundRect(new RectF(300, 100, 502, 192), 12, 12, hudBgPaint);
            hudTextPaint.setColor(Color.rgb(122, 199, 255));
            hudTextPaint.setTextSize(17f);
            canvas.drawText("对手: " + rivalName, 310, 126, hudTextPaint);
            hudTextPaint.setColor(Color.WHITE);
            canvas.drawText("对方得分: " + rivalScore, 310, 152, hudTextPaint);
            hudTextPaint.setColor(rivalAlive ? Color.rgb(46, 196, 182) : Color.rgb(230, 57, 70));
            canvas.drawText(rivalAlive ? ("作战中 HP " + rivalHp) : "已阵亡", 310, 178, hudTextPaint);
        } else if (dailyChallenge != null && !dailyChallenge.date.isEmpty()) {
            canvas.drawRoundRect(new RectF(300, 44, 502, 102), 12, 12, hudBgPaint);
            hudTextPaint.setColor(Color.rgb(255, 183, 3));
            hudTextPaint.setTextSize(18f);
            canvas.drawText("每日挑战 " + dailyChallenge.date, 312, 78, hudTextPaint);
        }
    }

    private void generateSupply(AbstractAircraft enemyAircraft, int supplyCount) {
        SupplyType[] supplyPool = getSupplyDropPool(enemyAircraft);
        if (supplyPool.length == 0 || supplyCount <= 0) {
            return;
        }
        int totalDrops = supplyCount;
        if (dailyChallenge != null && dailyChallenge.supplyDropBonus > 0 && Math.random() < dailyChallenge.supplyDropBonus) {
            totalDrops++;
        }
        int baseLocationX = enemyAircraft.getLocationX();
        int locationY = enemyAircraft.getLocationY();
        int centerIndex = totalDrops / 2;
        for (int i = 0; i < totalDrops; i++) {
            int locationX = Math.max(20, Math.min(GameConfig.WINDOW_WIDTH - 20,
                    baseLocationX + (i - centerIndex) * GameConfig.SUPPLY_X_SPACING));
            SupplyType dropType = supplyPool[(int) (Math.random() * supplyPool.length)];
            supplies.add(SupplyFactory.createSupply(dropType, locationX, locationY, 0, GameConfig.SUPPLY_SPEED_Y));
        }
    }

    private void registerSupplyEffectObservers(AbstractSupply supply) {
        if (!(supply instanceof EffectSupplySubject)) {
            return;
        }
        EffectSupplySubject subject = (EffectSupplySubject) supply;
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid()) {
                subject.addObserver(enemyAircraft);
            }
        }
        if (supply instanceof FreezeSupply || supply instanceof BombSupply) {
            for (BaseBullet enemyBullet : enemyBullets) {
                if (!enemyBullet.notValid()) {
                    subject.addObserver(enemyBullet);
                }
            }
        }
    }

    private void addBombScore(BombSupply bombSupply) {
        int destroyedCount = bombSupply.getDestroyedScoreCount();
        if (destroyedCount > 0) {
            score += destroyedCount * GameConfig.SCORE_PER_MOB_DESTROY;
        }
    }

    protected void spawnBossIfNeeded() {
        if (!shouldSpawnBoss() || hasActiveBoss()) {
            return;
        }
        enemyAircrafts.add(createBossEnemy());
        int step = (dailyChallenge != null && dailyChallenge.bossScoreThreshold > 0)
                ? dailyChallenge.bossScoreThreshold
                : getBossSpawnThreshold();
        nextBossSpawnScore += step;
    }

    private boolean hasActiveBoss() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid() && enemyAircraft instanceof BossEnemy) {
                return true;
            }
        }
        return false;
    }

    protected AbstractAircraft createBossEnemy() {
        bossSpawnCount++;
        if (audioCallback != null) {
            audioCallback.onStartBossBgm();
        }
        int hp = scaleEnemyHpForDaily(getBossHp());
        return bossEnemyFactory.createEnemy(GameConfig.WINDOW_WIDTH / 2, GameConfig.BOSS_ENEMY_LOCATION_Y,
                GameConfig.BOSS_ENEMY_SPEED_X, 0, hp);
    }

    protected AbstractAircraft createEnemyAircraft() {
        double random = Math.random();
        int locationX = (int) (30 + Math.random() * (GameConfig.WINDOW_WIDTH - 60));
        int locationY = (int) (Math.random() * GameConfig.WINDOW_HEIGHT * GameConfig.ENEMY_SPAWN_Y_BAND_FACTOR);
        double aceP = getAceProbability();
        double sharpP = getSharpProbability();
        double eliteP = getEliteProbability();

        if (random < aceP) {
            int sx = locationX < GameConfig.WINDOW_WIDTH / 2 ? getEnemySpeedX(AceEnemy.class) : -getEnemySpeedX(AceEnemy.class);
            return aceEnemyFactory.createEnemy(locationX, locationY, sx, getEnemySpeedY(AceEnemy.class),
                    scaleEnemyHpForDaily(getEnemyHp(AceEnemy.class)));
        }
        if (random < aceP + sharpP) {
            int sx = locationX < GameConfig.WINDOW_WIDTH / 2 ? GameConfig.SHARP_ENEMY_SPEED_X : -GameConfig.SHARP_ENEMY_SPEED_X;
            return sharpEnemyFactory.createEnemy(locationX, locationY, sx, getEnemySpeedY(SharpEnemy.class),
                    scaleEnemyHpForDaily(getEnemyHp(SharpEnemy.class)));
        }
        if (random < aceP + sharpP + eliteP) {
            return eliteEnemyFactory.createEnemy(locationX, locationY, 0, getEnemySpeedY(EliteEnemy.class),
                    scaleEnemyHpForDaily(getEnemyHp(EliteEnemy.class)));
        }
        return mobEnemyFactory.createEnemy(locationX, locationY, 0, getEnemySpeedY(MobEnemy.class),
                scaleEnemyHpForDaily(getEnemyHp(MobEnemy.class)));
    }

    private int scaleEnemyHpForDaily(int baseHp) {
        if (dailyChallenge != null && dailyChallenge.enemyHpScale > 0.1) {
            return Math.max(10, (int) Math.round(baseHp * dailyChallenge.enemyHpScale));
        }
        return baseHp;
    }

    private SupplyType[] getSupplyDropPool(AbstractAircraft enemyAircraft) {
        if (enemyAircraft instanceof AceEnemy || enemyAircraft instanceof BossEnemy) {
            return new SupplyType[]{SupplyType.BLOOD, SupplyType.FIRE, SupplyType.FIRE_PLUS, SupplyType.BOMB, SupplyType.FREEZE};
        }
        if (enemyAircraft instanceof SharpEnemy) {
            return new SupplyType[]{SupplyType.BLOOD, SupplyType.FIRE, SupplyType.FIRE_PLUS, SupplyType.BOMB};
        }
        if (enemyAircraft instanceof EliteEnemy) {
            return new SupplyType[]{SupplyType.BLOOD, SupplyType.FIRE, SupplyType.FIRE_PLUS};
        }
        return new SupplyType[0];
    }

    private void recordEnemyKill(AbstractAircraft enemyAircraft) {
        if (enemyAircraft instanceof BossEnemy) {
            bossKilled++;
        } else if (enemyAircraft instanceof AceEnemy) {
            aceKilled++;
        } else if (enemyAircraft instanceof SharpEnemy) {
            sharpKilled++;
        } else if (enemyAircraft instanceof EliteEnemy) {
            eliteKilled++;
        } else if (enemyAircraft instanceof MobEnemy) {
            mobKilled++;
        }
    }

    private void handleEnemyDestroyed(AbstractAircraft enemyAircraft) {
        score += GameConfig.SCORE_PER_MOB_DESTROY;
        recordEnemyKill(enemyAircraft);
        if (enemyAircraft instanceof BossEnemy && audioCallback != null) {
            audioCallback.onStopBossBgmAndResume();
        }
        generateSupply(enemyAircraft, enemyAircraft instanceof BossEnemy ? GameConfig.BOSS_SUPPLY_DROP_COUNT : 1);
    }

    public int getScore() {
        return score;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    // ============ Template Method Hooks ============

    protected boolean shouldSpawnBoss() {
        return score >= nextBossSpawnScore;
    }

    protected int getBossSpawnThreshold() {
        return GameConfig.BOSS_SPAWN_SCORE_THRESHOLD;
    }

    protected int getBossHp() {
        return GameConfig.BOSS_ENEMY_HP;
    }

    protected int getEnemyMaxNumber() {
        return GameConfig.ENEMY_MAX_NUMBER;
    }

    protected double getAceProbability() {
        return GameConfig.ACE_ENEMY_PROBABILITY;
    }

    protected double getSharpProbability() {
        return GameConfig.SHARP_ENEMY_PROBABILITY;
    }

    protected double getEliteProbability() {
        return GameConfig.ELITE_ENEMY_PROBABILITY;
    }

    protected int getEnemySpeedY(Class<? extends AbstractAircraft> enemyClass) {
        if (enemyClass == AceEnemy.class) return GameConfig.ACE_ENEMY_SPEED_Y;
        if (enemyClass == SharpEnemy.class) return GameConfig.SHARP_ENEMY_SPEED_Y;
        if (enemyClass == EliteEnemy.class) return GameConfig.ELITE_ENEMY_SPEED_Y;
        return GameConfig.MOB_ENEMY_SPEED_Y;
    }

    protected int getEnemySpeedX(Class<? extends AbstractAircraft> enemyClass) {
        if (enemyClass == AceEnemy.class) return GameConfig.ACE_ENEMY_SPEED_X;
        return 0;
    }

    protected int getEnemyHp(Class<? extends AbstractAircraft> enemyClass) {
        if (enemyClass == AceEnemy.class) return GameConfig.ACE_ENEMY_HP;
        if (enemyClass == SharpEnemy.class) return GameConfig.SHARP_ENEMY_HP;
        if (enemyClass == EliteEnemy.class) return GameConfig.ELITE_ENEMY_HP;
        return GameConfig.MOB_ENEMY_HP;
    }

    protected double getEnemySpawnCycle() {
        return enemySpawnCycle;
    }

    protected double getShootCycle() {
        return shootCycle;
    }

    protected void applyTimeProgression() {
    }
}
