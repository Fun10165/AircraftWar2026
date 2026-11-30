package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.strategy.AceSpreadShootStrategy;

/**
 * 王牌敌机
 * 高速移动，扇形射击
 * @author hitsz
 */
public class AceEnemy extends AbstractAircraft {

    public AceEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        boundMode = BoundMode.BOTTOM_ONLY;
        setShootStrategy(new AceSpreadShootStrategy());
    }

    @Override
    public int applyBombEffect() {
        decreaseHp(GameConfig.BOMB_DAMAGE_TO_ACE);
        if (getHp() <= 0) {
            vanish();
            return 1;
        }
        return 0;
    }

    @Override
    public void applyFreezeEffect() {
        int token = slowMotion(GameConfig.ACE_FREEZE_SLOW_FACTOR);
        startMotionRestoreTask(token, GameConfig.ACE_SLOW_DURATION_MS);
    }
}
