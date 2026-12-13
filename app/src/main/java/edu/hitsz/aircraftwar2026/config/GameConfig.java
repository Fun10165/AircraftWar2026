package edu.hitsz.aircraftwar2026.config;

/**
 * Gameplay constants centralized for configuration and tuning.
 * Future lab requirements (spawn rates, boss thresholds, drop probabilities,
 * bullet counts, supply effects, etc.) can be added here.
 */
public class GameConfig {

    // ============== Window & Display ==============
    public static final int WINDOW_WIDTH = 512;
    public static final int WINDOW_HEIGHT = 768;

    // ============== Game Loop ==============
    /** Time interval in ms between game updates (controls refresh rate). */
    public static final int TIME_INTERVAL = 40;

    // ============== Enemy Aircraft ==============
    /** Maximum number of enemy aircraft on screen. */
    public static final int ENEMY_MAX_NUMBER = 5;

    /** Enemy spawn cycle (in game ticks, not real time). */
    public static final double ENEMY_SPAWN_CYCLE = 20;

    /** Mob enemy vertical speed (pixels per tick, positive = downward). */
    public static final int MOB_ENEMY_SPEED_Y = 6;

    /** Mob enemy initial/max HP. */
    public static final int MOB_ENEMY_HP = 30;

    // ============== Hero Aircraft ==============
    /** Hero aircraft initial HP. */
    public static final int HERO_HP = 300;

    /** Hero aircraft shoot cycle (in game ticks, ~3.1 shots/sec). */
    public static final int HERO_SHOOT_CYCLE = 8;

    /** Default enemy shoot cycle (in game ticks). */
    public static final double SHOOT_CYCLE = 24;

    /** Number of bullets per hero shoot action. */
    public static final int HERO_SHOOT_NUM = 1;

    /** Hero bullet damage per hit. */
    public static final int HERO_BULLET_DAMAGE = 30;

    /** Hero bullet direction: -1 = upward, 1 = downward. */
    public static final int HERO_BULLET_DIRECTION = -1;

    /** Blood supply HP recovery amount. */
    public static final int BLOOD_SUPPLY_RECOVER_HP = 50;

    /** Forgiving inner hitbox ratio for aircraft sprites (standard arcade shmup feel). */
    public static final double AIRCRAFT_HITBOX_SCALE = 0.72;

    /** Damage taken when hero collides with a non-boss enemy aircraft. */
    public static final int HERO_CRASH_DAMAGE = 80;

    /** Damage taken when hero collides with a boss enemy aircraft. */
    public static final int BOSS_CRASH_DAMAGE = 120;

    /** Post-collision invulnerability duration in game ticks (25 ticks = 1.0s). */
    public static final int HERO_INVINCIBLE_TICKS = 25;

    /** Hero spread-shot bullet vertical spawn offset from the aircraft center. */
    public static final int HERO_SPREAD_BULLET_Y_OFFSET = 2;

    /** Hero straight-shot bullet horizontal spawn offset factor (bullet x = center + factor * (i - centerIdx)). */
    public static final int HERO_STRAIGHT_BULLET_X_OFFSET = 10;

    /** Hero spread-shot horizontal bullet speeds. */
    public static final int[] HERO_SPREAD_BULLET_SPEED_X = {-3, 0, 3};

    /** Hero spread-shot horizontal bullet spawn offsets. */
    public static final int[] HERO_SPREAD_BULLET_OFFSET_X = {-15, 0, 15};

    /** Hero ring-shot bullet velocity vectors. */
    public static final int[][] HERO_RING_BULLET_VECTORS = {
            {0, -14}, {10, -10}, {12, 0}, {10, 10},
            {0, 12}, {-10, 10}, {-12, 0}, {-10, -10}
    };

    /** Hero ring-shot bullet spawn offsets. */
    public static final int[][] HERO_RING_BULLET_OFFSETS = {
            {0, -10}, {7, -7}, {10, 0}, {7, 7},
            {0, 10}, {-7, 7}, {-10, 0}, {-7, -7}
    };

    // ============== Supply ==============
    /** Supply vertical speed (pixels per tick, positive = downward). */
    public static final int SUPPLY_SPEED_Y = 4;

    /** Horizontal spacing between dropped supplies. */
    public static final int SUPPLY_X_SPACING = 30;

    /** Number of supplies dropped by a boss enemy. */
    public static final int BOSS_SUPPLY_DROP_COUNT = 3;

    // ============== Enemy Spawn Probabilities ==============
    /** Enemy spawn Y band as a fraction of window height (top of screen). */
    public static final double ENEMY_SPAWN_Y_BAND_FACTOR = 0.05;

    /** Spawn probability for Ace enemy. */
    public static final double ACE_ENEMY_PROBABILITY = 0.1;

    /** Spawn probability for Sharp enemy. */
    public static final double SHARP_ENEMY_PROBABILITY = 0.15;

    /** Spawn probability for Elite enemy. */
    public static final double ELITE_ENEMY_PROBABILITY = 0.25;

    // ============== Scoring ==============
    /** Score awarded per mob enemy destroyed. */
    public static final int SCORE_PER_MOB_DESTROY = 10;

    /** Directory for file-backed leaderboard data. */
    public static final String SCORE_DATA_DIRECTORY = "data";

    /** Default player name used when the user leaves the name empty. */
    public static final String DEFAULT_PLAYER_NAME = "Player";

    /** Maximum stored player-name length to keep leaderboard files bounded. */
    public static final int MAX_PLAYER_NAME_LENGTH = 32;

    /** Maximum records retained per difficulty leaderboard. */
    public static final int MAX_SCORE_RECORDS_PER_DIFFICULTY = 100;

    /** Maximum score file size accepted before ignoring corrupted/oversized input. */
    public static final long MAX_SCORE_FILE_BYTES = 128 * 1024;

    /** Fire-power supply duration in milliseconds before restoring straight shooting. */
    public static final int FIRE_SUPPLY_DURATION_MS = 8000;

    /** Difficulty progression interval in game ticks. */
    public static final int DIFFICULTY_INCREASE_INTERVAL_TICKS = 500;

    /** Maximum time-based difficulty level for normal mode. */
    public static final int NORMAL_MAX_DIFFICULTY_LEVEL = 5;

    /** Maximum time-based difficulty level for hard mode. */
    public static final int HARD_MAX_DIFFICULTY_LEVEL = 8;

    /** Minimum enemy spawn cycle after difficulty scaling. */
    public static final double MIN_ENEMY_SPAWN_CYCLE = 8;

    /** Minimum shooting cycle after difficulty scaling. */
    public static final double MIN_SHOOT_CYCLE = 8;

    /** Enemy HP multiplier increment per difficulty level. */
    public static final double ENEMY_HP_LEVEL_SCALE = 0.15;

    /** Enemy speed multiplier increment per difficulty level. */
    public static final double ENEMY_SPEED_LEVEL_SCALE = 0.10;

    /** Boss HP increase per spawn in hard mode. */
    public static final int HARD_BOSS_HP_INCREASE_PER_SPAWN = 100;

    /** Bomb damage applied to Ace enemies. */
    public static final int BOMB_DAMAGE_TO_ACE = 20;

    /** Freeze duration for elite enemies in milliseconds. */
    public static final int ELITE_FREEZE_DURATION_MS = 4000;

    /** Freeze duration for sharp enemies in milliseconds. */
    public static final int SHARP_FREEZE_DURATION_MS = 3000;

    /** Slow duration for ace enemies in milliseconds. */
    public static final int ACE_SLOW_DURATION_MS = 5000;

    /** Freeze duration for enemy bullets in milliseconds. */
    public static final int ENEMY_BULLET_FREEZE_DURATION_MS = 5000;

    /** Movement scale used when Ace enemies are slowed by freeze supply. */
    public static final double ACE_FREEZE_SLOW_FACTOR = 0.35;

    // ============== Audio ==============
    public static final String BGM_AUDIO_PATH = "src/videos/bgm.wav";
    public static final String BOSS_BGM_AUDIO_PATH = "src/videos/bgm_boss.wav";
    public static final String BULLET_HIT_AUDIO_PATH = "src/videos/bullet_hit.wav";
    public static final String BOMB_EXPLOSION_AUDIO_PATH = "src/videos/bomb_explosion.wav";
    public static final String GET_SUPPLY_AUDIO_PATH = "src/videos/get_supply.wav";
    public static final String GAME_OVER_AUDIO_PATH = "src/videos/game_over.wav";

    // ============== Bullet Kinematics ==============
    /** Hero bullet vertical speed increment when shooting. */
    public static final int HERO_BULLET_SPEED_Y_INCREMENT = 14;

    // ============== Enemy Bullet Geometry ==============
    /** Elite single-row bullet vertical spawn offset from aircraft center. */
    public static final int ELITE_BULLET_SPAWN_Y_OFFSET = 5;

    /** Sharp double-row bullet vertical spawn offset from aircraft center. */
    public static final int SHARP_BULLET_SPAWN_Y_OFFSET = 5;

    /** Ace spread bullet vertical spawn offset from aircraft center. */
    public static final int ACE_BULLET_SPAWN_Y_OFFSET = 5;

    /** Elite single-row bullet horizontal spawn offset (x spacing factor). */
    public static final int ELITE_SINGLE_BULLET_X_OFFSET = 10;

    /** Sharp double-row bullet horizontal spawn offset (x spacing factor). */
    public static final int SHARP_DOUBLE_BULLET_X_OFFSET = 15;

    /** Ace spread bullet horizontal spawn offset (x spacing factor). */
    public static final int ACE_SPREAD_BULLET_X_OFFSET = 15;

    // ============== Enemy Shoot Strategy ==============
    /** Enemy bullet direction: 1 = downward. */
    public static final int ENEMY_BULLET_DIRECTION = 1;

    /** Number of bullets in elite single-row shoot. */
    public static final int ELITE_SINGLE_ROW_BULLET_COUNT = 1;

    /** Number of bullets in sharp double-row shoot. */
    public static final int SHARP_DOUBLE_ROW_BULLET_COUNT = 2;

    /** Number of bullets in ace spread shoot. */
    public static final int ACE_SPREAD_BULLET_COUNT = 3;

    // ============== Elite Enemy ==============
    /** Elite enemy vertical speed (pixels per tick). */
    public static final int ELITE_ENEMY_SPEED_Y = 4;

    /** Elite enemy initial/max HP. */
    public static final int ELITE_ENEMY_HP = 60;

    /** Elite enemy bullet damage per hit. */
    public static final int ELITE_BULLET_DAMAGE = 10;

    /** Elite enemy bullet vertical speed. */
    public static final int ELITE_BULLET_SPEED_Y = 6;

    // ============== Sharp Enemy (Elite Plus) ==============
    /** Sharp enemy vertical speed (pixels per tick). */
    public static final int SHARP_ENEMY_SPEED_Y = 5;

    /** Sharp enemy horizontal speed for visible lateral motion. */
    public static final int SHARP_ENEMY_SPEED_X = 2;

    /** Sharp enemy initial/max HP. */
    public static final int SHARP_ENEMY_HP = 80;

    /** Sharp enemy bullet damage per hit. */
    public static final int SHARP_BULLET_DAMAGE = 15;

    /** Sharp enemy bullet vertical speed. */
    public static final int SHARP_BULLET_SPEED_Y = 7;

    // ============== Ace Enemy ==============
    /** Ace enemy vertical speed (pixels per tick). */
    public static final int ACE_ENEMY_SPEED_Y = 8;

    /** Ace enemy horizontal speed for visible lateral motion. */
    public static final int ACE_ENEMY_SPEED_X = 3;

    /** Ace enemy initial/max HP. */
    public static final int ACE_ENEMY_HP = 45;

    /** Ace enemy bullet damage per hit. */
    public static final int ACE_BULLET_DAMAGE = 12;

    /** Ace enemy bullet horizontal speed increment for fan spread. */
    public static final int ACE_BULLET_SPEED_X = 2;

    /** Ace enemy bullet vertical speed. */
    public static final int ACE_BULLET_SPEED_Y = 8;

    // ============== Boss Enemy ==============
    /** Score threshold between boss spawns. */
    public static final int BOSS_SPAWN_SCORE_THRESHOLD = 400;

    /** Manual debug spawn y location near the top. */
    public static final int DEBUG_SPAWN_LOCATION_Y = 120;

    /** Horizontal spacing between manually spawned debug enemies. */
    public static final int DEBUG_SPAWN_X_SPACING = 80;

    /** Boss enemy fixed vertical spawn/movement line near the top. */
    public static final int BOSS_ENEMY_LOCATION_Y = 120;

    /** Boss enemy horizontal speed for lateral-only movement. */
    public static final int BOSS_ENEMY_SPEED_X = 3;

    /** Boss enemy vertical speed (pixels per tick). */
    public static final int BOSS_ENEMY_SPEED_Y = 3;

    /** Boss enemy initial/max HP. */
    public static final int BOSS_ENEMY_HP = 300;

    /** Boss enemy bullet damage per hit. */
    public static final int BOSS_BULLET_DAMAGE = 15;

    /** Boss enemy bullet vertical speed. */
    public static final int BOSS_BULLET_SPEED_Y = 6;

    /** Number of bullets in one boss ring-shot volley. */
    public static final int BOSS_RING_BULLET_COUNT = 12;

    /** Boss ring-shot bullet spawn radius from the boss center. */
    public static final int BOSS_RING_BULLET_OFFSET_RADIUS = 16;

    // Private constructor: utility class, not meant to be instantiated.
    private GameConfig() {
    }
}
