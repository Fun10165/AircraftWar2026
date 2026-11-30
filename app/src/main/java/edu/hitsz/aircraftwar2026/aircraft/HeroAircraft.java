package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.application.ImageManager;
import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.strategy.HeroRingShootStrategy;
import edu.hitsz.aircraftwar2026.strategy.HeroSpreadShootStrategy;
import edu.hitsz.aircraftwar2026.strategy.HeroStraightShootStrategy;

/**
 * Hero aircraft controlled by touch input (Singleton pattern).
 */
public class HeroAircraft extends AbstractAircraft {

    private static HeroAircraft instance;
    private int fireEffectVersion = 0;

    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        switchToStraightShoot();
    }

    private static int defaultHeroY() {
        int heroHeight = ImageManager.HERO_IMAGE != null ? ImageManager.HERO_IMAGE.getHeight() : 96;
        return GameConfig.WINDOW_HEIGHT - heroHeight;
    }

    public static synchronized HeroAircraft getInstance() {
        if (instance == null) {
            instance = new HeroAircraft(
                    GameConfig.WINDOW_WIDTH / 2,
                    defaultHeroY(),
                    0, 0, GameConfig.HERO_HP);
        }
        return instance;
    }

    public void reset() {
        this.locationX = GameConfig.WINDOW_WIDTH / 2;
        this.locationY = defaultHeroY();
        this.speedX = 0;
        this.speedY = 0;
        this.hp = GameConfig.HERO_HP;
        this.maxHp = GameConfig.HERO_HP;
        this.valid = true;
        this.image = null;
        this.width = -1;
        this.height = -1;
        fireEffectVersion++;
        switchToStraightShoot();
    }

    @Override
    public void forward() {
    }

    public void switchToStraightShoot() {
        setShootStrategy(new HeroStraightShootStrategy());
    }

    public void switchToSpreadShoot() {
        if (getShootStrategy() instanceof HeroRingShootStrategy) {
            return;
        }
        if (!(getShootStrategy() instanceof HeroSpreadShootStrategy)) {
            setShootStrategy(new HeroSpreadShootStrategy());
        }
    }

    public void switchToRingShoot() {
        if (!(getShootStrategy() instanceof HeroRingShootStrategy)) {
            setShootStrategy(new HeroRingShootStrategy());
        }
    }

    public synchronized int switchToSpreadShootForDuration() {
        if (getShootStrategy() instanceof HeroRingShootStrategy) {
            return -1;
        }
        switchToSpreadShoot();
        fireEffectVersion++;
        return fireEffectVersion;
    }

    public synchronized int switchToRingShootForDuration() {
        switchToRingShoot();
        fireEffectVersion++;
        return fireEffectVersion;
    }

    public synchronized void restoreStraightShootIfCurrent(int effectVersion) {
        if (effectVersion == fireEffectVersion) {
            switchToStraightShoot();
        }
    }
}
