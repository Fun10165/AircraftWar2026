package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;

import java.util.LinkedList;
import java.util.List;

public class AceSpreadShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> bullets = new LinkedList<>();
        int shootNum = GameConfig.ACE_SPREAD_BULLET_COUNT;
        int direction = GameConfig.ENEMY_BULLET_DIRECTION;
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * GameConfig.ACE_BULLET_SPAWN_Y_OFFSET;
        int speedY = aircraft.getSpeedY() + direction * GameConfig.ACE_BULLET_SPEED_Y;
        for (int i = 0; i < shootNum; i++) {
            int speedX = (i - shootNum / 2) * GameConfig.ACE_BULLET_SPEED_X;
            bullets.add(new EnemyBullet(
                    x + (i - shootNum / 2) * GameConfig.ACE_SPREAD_BULLET_X_OFFSET,
                    y,
                    speedX,
                    speedY,
                    GameConfig.ACE_BULLET_DAMAGE
            ));
        }
        return bullets;
    }

}
