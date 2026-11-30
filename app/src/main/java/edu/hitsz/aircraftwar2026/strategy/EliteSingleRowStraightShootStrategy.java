package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;

import java.util.LinkedList;
import java.util.List;

public class EliteSingleRowStraightShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> bullets = new LinkedList<>();
        int shootNum = GameConfig.ELITE_SINGLE_ROW_BULLET_COUNT;
        int direction = GameConfig.ENEMY_BULLET_DIRECTION;
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * GameConfig.ELITE_BULLET_SPAWN_Y_OFFSET;
        int speedY = aircraft.getSpeedY() + direction * GameConfig.ELITE_BULLET_SPEED_Y;
        for (int i = 0; i < shootNum; i++) {
            bullets.add(new EnemyBullet(
                    x + (i * 2 - shootNum + 1) * GameConfig.ELITE_SINGLE_BULLET_X_OFFSET,
                    y,
                    0,
                    speedY,
                    GameConfig.ELITE_BULLET_DAMAGE
            ));
        }
        return bullets;
    }

}
