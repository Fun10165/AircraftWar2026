package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.strategy.EliteSingleRowStraightShootStrategy;

/**
 * 精英敌机
 * 可射击、掉落道具
 * @author hitsz
 */
public class EliteEnemy extends AbstractAircraft {

    public EliteEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        boundMode = BoundMode.BOTTOM_ONLY;
        setShootStrategy(new EliteSingleRowStraightShootStrategy());
    }

    @Override
    public void applyFreezeEffect() {
        int token = freezeMotion();
        startMotionRestoreTask(token, GameConfig.ELITE_FREEZE_DURATION_MS);
    }
}
