package edu.hitsz.aircraftwar2026.bullet;

import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.observer.SupplyEffectObserver;

/**
 * 子弹基类
 *
 * @author hitsz
 */
public abstract class BaseBullet extends AbstractFlyingObject implements SupplyEffectObserver {

    private int damage = 0;

    public int getDamage() {
        return damage;
    }

    public BaseBullet(int locationX, int locationY, int speedX, int speedY, int damage) {
        super(locationX, locationY, speedX, speedY);
        this.damage = damage;
        boundMode = BoundMode.ALL;
    }

    @Override
    public int applyBombEffect() {
        vanish();
        return 0;
    }

    @Override
    public void applyFreezeEffect() {
        int token = freezeMotion();
        Thread restoreThread = new Thread(() -> {
            try {
                Thread.sleep(GameConfig.ENEMY_BULLET_FREEZE_DURATION_MS);
                restoreMotionIfCurrent(token);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "enemy-bullet-freeze-restore");
        restoreThread.setDaemon(true);
        restoreThread.start();
    }
}
