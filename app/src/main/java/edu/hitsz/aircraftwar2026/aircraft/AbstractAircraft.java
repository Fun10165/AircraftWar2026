package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.observer.SupplyEffectObserver;
import edu.hitsz.aircraftwar2026.strategy.ShootStrategy;

import java.util.Collections;
import java.util.List;

/**
 * 所有种类飞机的抽象父类
 *
 * @author hitsz
 */
public abstract class AbstractAircraft extends AbstractFlyingObject implements SupplyEffectObserver {

    //最大生命值
    protected int maxHp;
    protected int hp;

    public int getHp() {
        return hp;
    }

    public void decreaseHp(int decrease) {
        hp -= decrease;
        if (hp <= 0) {
            hp = 0;
        }
    }

    public void increaseHp(int increase) {
        if (increase <= 0) {
            return;
        }
        long recoveredHp = (long) hp + increase;
        hp = (int) Math.min(recoveredHp, maxHp);
    }

    private ShootStrategy shootStrategy;

    protected ShootStrategy getShootStrategy() {
        return shootStrategy;
    }

    protected void setShootStrategy(ShootStrategy shootStrategy) {
        this.shootStrategy = shootStrategy;
    }

    public AbstractAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY);
        this.hp = hp;
        this.maxHp = hp;
    }


    /**
     * 飞机射击方法
     *
     * @return 可射击对象需实现，返回子弹列表
     * 非可射击对象空实现，返回空列表
     */
    public List<BaseBullet> shoot() {
        if (shootStrategy == null) {
            return Collections.emptyList();
        }
        return shootStrategy.shoot(this);
    }

    @Override
    public int applyBombEffect() {
        vanish();
        return 1;
    }

    @Override
    public void applyFreezeEffect() {
        int token = freezeMotion();
        startMotionRestoreTask(token, GameConfig.ELITE_FREEZE_DURATION_MS);
    }

    protected void startMotionRestoreTask(int token, int durationMs) {
        Thread restoreThread = new Thread(() -> {
            try {
                Thread.sleep(durationMs);
                restoreMotionIfCurrent(token);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, getClass().getSimpleName() + "-motion-restore");
        restoreThread.setDaemon(true);
        restoreThread.start();
    }

}
