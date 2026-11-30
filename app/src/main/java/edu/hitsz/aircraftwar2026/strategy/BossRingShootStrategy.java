package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.EnemyBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;

import java.util.LinkedList;
import java.util.List;

public class BossRingShootStrategy implements ShootStrategy {
    private static final int BULLET_SPEED = GameConfig.BOSS_BULLET_SPEED_Y;

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> bullets = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY();
        double angleStep = 2 * Math.PI / GameConfig.BOSS_RING_BULLET_COUNT;
        for (int i = 0; i < GameConfig.BOSS_RING_BULLET_COUNT; i++) {
            double angle = i * angleStep;
            int speedX = (int) Math.round(Math.cos(angle) * BULLET_SPEED);
            int speedY = (int) Math.round(Math.sin(angle) * BULLET_SPEED);
            int offsetX = (int) Math.round(Math.cos(angle) * GameConfig.BOSS_RING_BULLET_OFFSET_RADIUS);
            int offsetY = (int) Math.round(Math.sin(angle) * GameConfig.BOSS_RING_BULLET_OFFSET_RADIUS);
            bullets.add(new EnemyBullet(
                    x + offsetX,
                    y + offsetY,
                    speedX,
                    speedY,
                    GameConfig.BOSS_BULLET_DAMAGE
            ));
        }
        return bullets;
    }

}
