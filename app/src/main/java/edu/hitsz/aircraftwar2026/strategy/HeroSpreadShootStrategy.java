package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.HeroBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;

import java.util.LinkedList;
import java.util.List;

public class HeroSpreadShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> bullets = new LinkedList<>();
        int direction = GameConfig.HERO_BULLET_DIRECTION;
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * GameConfig.HERO_SPREAD_BULLET_Y_OFFSET;
        int speedY = aircraft.getSpeedY() + direction * GameConfig.HERO_BULLET_SPEED_Y_INCREMENT;
        for (int i = 0; i < GameConfig.HERO_SPREAD_BULLET_SPEED_X.length; i++) {
            bullets.add(new HeroBullet(
                    x + GameConfig.HERO_SPREAD_BULLET_OFFSET_X[i],
                    y,
                    GameConfig.HERO_SPREAD_BULLET_SPEED_X[i],
                    speedY,
                    GameConfig.HERO_BULLET_DAMAGE
            ));
        }
        return bullets;
    }

}
