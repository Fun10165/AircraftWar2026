package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.strategy.BossRingShootStrategy;

/**
 * Boss敌机
 * 拥有更高的生命值和攻击力
 * @author hitsz
 */
public class BossEnemy extends AbstractAircraft {

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setShootStrategy(new BossRingShootStrategy());
    }

    @Override
    public int applyBombEffect() {
        return 0;
    }

    @Override
    public void applyFreezeEffect() {
    }

    @Override
    public void forward() {
        int minX = getWidth() / 2;
        int maxX = GameConfig.WINDOW_WIDTH - getWidth() / 2;

        locationY = GameConfig.BOSS_ENEMY_LOCATION_Y;
        locationX += speedX;

        if (locationX <= minX) {
            locationX = minX;
            speedX = Math.abs(speedX);
        } else if (locationX >= maxX) {
            locationX = maxX;
            speedX = -Math.abs(speedX);
        }
    }
}
