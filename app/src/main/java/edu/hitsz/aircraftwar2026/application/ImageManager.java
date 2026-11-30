package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.aircraft.AceEnemy;
import edu.hitsz.aircraftwar2026.aircraft.BossEnemy;
import edu.hitsz.aircraftwar2026.aircraft.EliteEnemy;
import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.aircraft.MobEnemy;
import edu.hitsz.aircraftwar2026.aircraft.SharpEnemy;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;
import edu.hitsz.aircraftwar2026.bullet.HeroBullet;
import edu.hitsz.aircraftwar2026.supply.AbstractSupply;
import edu.hitsz.aircraftwar2026.supply.BloodSupply;
import edu.hitsz.aircraftwar2026.supply.BombSupply;
import edu.hitsz.aircraftwar2026.supply.FirePlusSupply;
import edu.hitsz.aircraftwar2026.supply.FireSupply;
import edu.hitsz.aircraftwar2026.supply.FreezeSupply;

import java.util.HashMap;
import java.util.Map;

/**
 * Android Bitmap-backed ImageManager.
 * Uses ApplicationContext and inScaled=false so sprite dimensions match the 512x768 virtual coordinate space.
 */
public class ImageManager {

    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();
    private static boolean initialized = false;
    private static Context appContext;

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap BACKGROUND_EASY_IMAGE;
    public static Bitmap BACKGROUND_NORMAL_IMAGE;
    public static Bitmap BACKGROUND_HARD_IMAGE;
    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PRO_ENEMY_IMAGE;
    public static Bitmap SHARP_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap BLOOD_SUPPLY_IMAGE;
    public static Bitmap FIRE_SUPPLY_IMAGE;
    public static Bitmap FIRE_PLUS_SUPPLY_IMAGE;
    public static Bitmap BOMB_SUPPLY_IMAGE;
    public static Bitmap FREEZE_SUPPLY_IMAGE;

    public static synchronized void init(Context context) {
        if (context == null) {
            return;
        }
        appContext = context.getApplicationContext();
        if (initialized && HERO_IMAGE != null) {
            return;
        }
        Resources res = appContext.getResources();
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inScaled = false;

        BACKGROUND_EASY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.bg, opts);
        BACKGROUND_NORMAL_IMAGE = BitmapFactory.decodeResource(res, R.drawable.bg2, opts);
        BACKGROUND_HARD_IMAGE = BitmapFactory.decodeResource(res, R.drawable.bg3, opts);
        BACKGROUND_IMAGE = BACKGROUND_EASY_IMAGE;

        HERO_IMAGE = BitmapFactory.decodeResource(res, R.drawable.hero, opts);
        MOB_ENEMY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.mob, opts);
        ELITE_ENEMY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.elite, opts);
        ELITE_PRO_ENEMY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.elite_pro, opts);
        SHARP_ENEMY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.elite_plus, opts);
        BOSS_ENEMY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.boss, opts);
        HERO_BULLET_IMAGE = BitmapFactory.decodeResource(res, R.drawable.bullet_hero, opts);
        ENEMY_BULLET_IMAGE = BitmapFactory.decodeResource(res, R.drawable.bullet_enemy, opts);
        BLOOD_SUPPLY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.prop_blood, opts);
        FIRE_SUPPLY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.prop_bullet, opts);
        FIRE_PLUS_SUPPLY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.prop_bullet_plus, opts);
        BOMB_SUPPLY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.prop_bomb, opts);
        FREEZE_SUPPLY_IMAGE = BitmapFactory.decodeResource(res, R.drawable.prop_freeze, opts);

        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ELITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SharpEnemy.class.getName(), SHARP_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(AceEnemy.class.getName(), ELITE_PRO_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(AbstractSupply.class.getName(), BLOOD_SUPPLY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BloodSupply.class.getName(), BLOOD_SUPPLY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FireSupply.class.getName(), FIRE_SUPPLY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FirePlusSupply.class.getName(), FIRE_PLUS_SUPPLY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BombSupply.class.getName(), BOMB_SUPPLY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FreezeSupply.class.getName(), FREEZE_SUPPLY_IMAGE);

        initialized = true;
    }

    public static Bitmap get(String className) {
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    public static Bitmap get(Object obj) {
        if (obj == null) {
            return null;
        }
        return get(obj.getClass().getName());
    }

    public static void setBackground(Difficulty difficulty) {
        if (difficulty == null) {
            BACKGROUND_IMAGE = BACKGROUND_EASY_IMAGE;
            return;
        }
        switch (difficulty) {
            case NORMAL:
                BACKGROUND_IMAGE = BACKGROUND_NORMAL_IMAGE;
                break;
            case HARD:
                BACKGROUND_IMAGE = BACKGROUND_HARD_IMAGE;
                break;
            case EASY:
            default:
                BACKGROUND_IMAGE = BACKGROUND_EASY_IMAGE;
                break;
        }
    }
}
