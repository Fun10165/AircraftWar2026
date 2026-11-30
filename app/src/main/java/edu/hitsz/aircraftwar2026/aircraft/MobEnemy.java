package edu.hitsz.aircraftwar2026.aircraft;

import edu.hitsz.aircraftwar2026.strategy.MobNoShootStrategy;

/**
 * 普通敌机
 * 不可射击、不掉落道具
 * @author hitsz
 */
public class MobEnemy extends AbstractAircraft {

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        boundMode = BoundMode.BOTTOM_ONLY;
        setShootStrategy(new MobNoShootStrategy());
    }

    @Override
    public void applyFreezeEffect() {
        freezeMotionPermanently();
    }
}
