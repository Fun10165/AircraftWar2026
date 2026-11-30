package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.strategy.SharpDoubleRowStraightShootStrategy;

/**
 * 精锐敌机（精英Plus）
 * 比精英敌机更快、更强
 * @author hitsz
 */
public class SharpEnemy extends EliteEnemy {

    public SharpEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setShootStrategy(new SharpDoubleRowStraightShootStrategy());
    }

    @Override
    public void applyFreezeEffect() {
        int token = freezeMotion();
        startMotionRestoreTask(token, GameConfig.SHARP_FREEZE_DURATION_MS);
    }

}
